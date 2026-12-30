# 心晴日记

基于 Spring Boot 与 Vue 3 的智能情绪日记系统。首次运行请先看[换机初始化](#换机初始化)，已配好本机环境可用 [Windows 启动器](#本机重启)。不配置模型密钥也可以记录、收藏、查询和查看统计。

[开发日志](docs/README.md) · [项目学习手册](docs/心晴日记-项目学习手册.md)

## 当前进度

截至 2026-12-30，[建表脚本](sql/schema.sql) 定义 6 张业务表。按 HTTP 方法和路径计，9 个控制器提供 31 个接口。本文描述当前源码，线上版本以实际部署的提交为准。

| 入口 | 接口数 | 用途 |
| --- | ---: | --- |
| `/api/auth`、`/api/user` | 3 + 3 | 注册、登录、退出、查资料、改昵称和密码 |
| `/api/tags`、`/api/diaries` | 1 + 6 + 2 | 标签、日记增删改查与收藏、单篇分析生成和读取 |
| `/api/statistics` | 8 | 日历、概览、趋势、分布、因素、热力图、连续天数和洞察 |
| `/api/reports` | 5 | 本周读取与生成、历史分页、详情和删除 |
| `/api/admin` | 3 | 看板、用户列表和启停 |

注册固定为 `USER`。登录页共用，普通用户进入首页，`ADMIN` 进入 `/admin/users`，后台显示管理员身份和用户名。角色来自 `sys_user.role`。[前端路由](frontend/src/router/index.js) 负责跳转，[后端鉴权](backend/src/main/java/cn/xinqing/diary/config/SecurityConfig.java) 按数据库中的角色和账号状态授权。管理员只能管理普通账号、查看汇总及维护本人资料，不能读取私人日记和周报。
后端已实现 `POST /api/auth/login` 和 `POST /api/auth/logout`。登录提交 username、password，成功时 data 包含 token、userId、username、nickname、role。退出请求通过 Authorization 请求头携带 Bearer 令牌，仅撤销当前令牌。活跃令牌保存在单个后端进程中，重启后需重新登录。

已联调 `GET /api/tags` 和前端标签多选。`POST /api/auth/register` 已在独立 MySQL 测试库验证。提交 JSON 字段 `username`（4～20 位）、`password`（8～64 位）、`nickname`（最多 20 字），均不能为空白。成功返回 HTTP 200，参数校验失败返回 400，用户名重复返回 409。响应体包含 `code`、`message` 和 `data`，注册时 `data` 为 null。

### 新增日记接口

`POST /api/diaries` 仅允许 USER，通过 Authorization 请求头携带 Bearer 令牌。用户 ID 取自已验证的 JWT。请求体示例仅含快速记录字段。

```json
{"moodType":"平静","moodScore":8,"recordType":0,"tagIds":[1,5]}
```

- moodType 为八种心情之一，moodScore 为 1～10 的整数。recordType 为 0 时不提交正文，为 1 时提交 content，去首尾空白后 1～5000 字。完整日记可附带最多 100 字的 title。
- tagIds 可省略，取自 GET /api/tags 的 id。服务端去重并检查标签存在性。成功返回 HTTP 200，Result.data 是新增记录的 ID。参数或标签无效返回 400，未认证返回 401。

### 查询、编辑与删除

以下接口沿用新增接口的身份要求。单篇操作按当前用户和日记 ID 共同定位，记录不存在或归属不符均返回 404。

| 方法与路径 | 参数和返回值 |
| --- | --- |
| GET /api/diaries | page 从 1 开始，pageSize 默认 10、范围 1～100。可选 keyword（最多 100 字，查标题和正文）、date（yyyy-MM-dd）、moodType（八种心情之一）、favoriteOnly（true 只看收藏），无条件时省略对应参数。data 包含 total、page、pageSize、records。 |
| GET /api/diaries/{id} | 列表和详情均含 favorite。详情返回完整 content、updateTime、tags 和 analyzed 等字段。列表只取正文前 100 字作为 contentPreview。 |
| PUT /api/diaries/{id} | 复用新增请求体，按完整表单提交。tagIds 省略或为空数组都会清空关联。支持 0→1 补写，禁止 1→0。保留记录时间，正文变化时移除旧分析。 |
| PUT /api/diaries/{id}/favorite?favorite=true | 传 true 收藏，false 取消。重复设置同一值保持原结果，保留正文版本时间。 |
| DELETE /api/diaries/{id} | 物理删除，级联清理 diary_tag 和 ai_analysis，保留 mood_tag。与 PUT 一样，成功返回 HTTP 200，data 为 null。 |

### 单篇 AI 分析

普通用户登录后访问，后端按 JWT 身份与日记 ID 检查归属。成功时 data 包含 emotions、reason、comfort、suggestions。两端的心情评分均由用户决定。

| 接口 | 行为 |
| --- | --- |
| POST /api/diaries/{id}/analysis | 无请求体。页面确认后，后端从数据库取正文交给 Flash。只支持完整日记。重新分析成功后覆盖原结果。 |
| GET /api/diaries/{id}/analysis | 读取已有结果，不调用模型。没有结果或无权访问该日记时返回 404。 |

POST 对快速记录返回 400，对不存在或不属于本人的日记返回 404。重复提交或生成期间日记已修改返回 409。模型调用或格式校验失败返回 500。修改正文会清除旧分析。

### 日历与统计接口

普通用户登录后查询本人的记录。按东八区自然日计算，包含起始日零点，不包含结束边界。均分按记录等权，返回时保留一位小数。无记录时均分为 null。

| GET 请求示例 | 成功响应中的 data |
| --- | --- |
| /api/statistics/calendar?month=2026-12 | 当月每天的 date、recordCount、averageScore、moodType。无记录时次数为 0，心情为空。选中日期后另用日记分页接口查当天详情。 |
| /api/statistics/overview | totalCount 统计全部记录，monthAverage 仅统计本月，recentDiaries 最多 5 条，按记录时间和 ID 倒序。 |
| /api/statistics/trend?days=30 | 按日期升序返回 date、averageScore。包含今天，days 默认 7，仅允许 7 或 30。空日期在图上断线。 |
| /api/statistics/distribution?days=7 | 每种心情的 moodType、recordCount。分母是区间内本人全部记录数。 |
| /api/statistics/factors?days=30 | 每个标签的 tagId、tagName、recordCount、averageScore，按出现次数降序排列。 |

以上两个分组接口的 days 默认 7，仅允许 7 或 30。空结果为数组，非法范围返回 400。

### AI 情绪周报

普通用户主动调用 `POST /api/reports/weekly`，无需请求体。按东八区本周一零点至请求时刻前汇总。少于 3 个记录日返回 400，同一实例上同一用户并发生成返回 409，模型调用或解析失败返回 500。成功时 data 包含 summary 和 suggestions（2～3 条）。仅向 Flash 发送记录数、记录天数、均分、心情分布和最多 5 个常用标签及次数。每人每周保存一份统计快照，由 `weekly_report(user_id, week_start)` 唯一约束保证。重新生成失败保留上次结果。

| 接口 | 行为 |
| --- | --- |
| GET /api/reports/weekly | 读取本周快照，刷新不调用模型 |
| GET /api/reports/history | 按周倒序分页查询本人周报 |
| GET /api/reports/{id} | 查看本人周报详情 |
| DELETE /api/reports/{id} | 确认后删除该周报，保留日记 |

### 年度足迹和情绪规律

- `GET /api/statistics/heatmap?year=2026` 按自然日展示日均分和记录次数。`GET /api/statistics/streak` 返回当前连续、最长连续和累计记录天数。同日多条只计一天。
- `POST /api/statistics/insight` 由用户主动触发。近 30 天至少记录 5 天并有足够对比数据时，提交汇总指标生成观察和建议，不发送日记正文。统计关联不能证明因果关系。

## 页面验收
| 位置 | 交互与验收要点 |
| --- | --- |
| 公共布局 | 默认头像位于右上角。菜单展示用户名，修改昵称和修改密码分别弹窗，退出登录使当前凭证失效。取消弹窗不提交，改名成功同步页面昵称。 |
| 首页与写日记页 | 共用 `frontend/src/components/DiaryForm.vue`。快速模式提供心情、评分与可选标签。完整模式增加标题、正文。未保存时切换到完整模式沿用选择，补写已保存记录沿用原 id 和时间，失败保留输入。 |
| 我的日记与详情 | 按关键词、日期、心情和收藏状态筛选并分页。用户确认后分析完整日记，可重新分析。改正文清除旧分析，删除日记同步清理关联。 |
| 统计页 | 已接入 7 天与 30 天趋势折线图、心情分布环形图与影响因素柱状图。 |
| AI 周报 | 只汇总本周一至当前时间，至少 3 个记录日。图表范围不影响周报。只发送汇总数据，保存每周快照，可查历史。 |
| 管理员后台 | 同一页展示用户与记录总数，按名称和状态分页管理普通账号。管理员不能阅读私人日记、分析或周报。 |

## 账号与后台接口

- 本人资料通过 `GET /api/user/profile` 查询。`PUT /api/user/profile` 修改昵称，`PUT /api/user/password` 修改密码后需重新登录。
- 管理员通过 `GET /api/admin/dashboard` 查看普通用户数和日记总数，`GET /api/admin/users` 筛选普通用户，`PUT /api/admin/users/{id}/status` 更新启停状态。线上权限回归待完成。

## 云端部署

当前使用 Render 和 TiDB Cloud Starter（MySQL 兼容模式）。本地 MySQL 与云端独立。已有数据的库不要重跑初始化或迁移。

1. 后端 Web Service 选择 Docker，根目录 `backend`，使用 [Dockerfile](backend/Dockerfile) 和 [Maven 镜像](backend/settings.xml)。[生产配置](backend/src/main/resources/application-prod.properties) 监听 0.0.0.0 和平台 PORT，默认 10000，数据库连接校验 TLS 主机身份。
2. 后端设置 `SPRING_PROFILES_ACTIVE=prod`、`DB_HOST`、`DB_PORT=4000`、`DB_NAME=mood_diary`、`DB_USER`、`DB_PASSWORD`、`JWT_SECRET`。使用受限应用账号和独立的 32 字节随机密钥的 Base64 值。可选 `AI_BASE_URL=https://api.deepseek.com`、`AI_MODEL=deepseek-flash` 和 `AI_API_KEY`。模型调用计费，避免记录密钥和正文。
3. 前端 Static Site 根目录 `frontend`，构建 `npm ci && npm run build`，发布 `dist`，不放后端凭据。按顺序配置 Rewrite，先将 `/api/*` 转到 `https://mood-diary-backend-d2uf.onrender.com/api/*`，再将 `/*` 转到 `/index.html`。另建服务时替换后端域名。
4. 访问 [登录页](https://mood-diary-frontend.onrender.com/login) 和[标签接口](https://mood-diary-frontend.onrender.com/api/tags)。已验证页面、12 项标签和原账号历史读取。免费后端休眠后首次访问可能超过前端超时，唤醒后再试。云端 AI 和管理权限待验收。

## 在 VS Code 中运行

用 VS Code 打开 mood-diary，以下 PowerShell 终端都从这里开始。服务已运行时直接访问 http://127.0.0.1:5173/ 。

Day 06 联调临时使用 5174 → 8081，默认配置仍为 5173 → 8080。重启时按下文使用默认端口，先确认端口空闲。若改用其他端口，需同步调整 Vite 代理目标并重新登录。

## 本机重启

### 双击启动（Windows）

在项目根目录双击 [start.cmd](start.cmd)，或在 VS Code 的 PowerShell 执行 `.\start.cmd`。入口仅为本次子进程指定执行策略，不更改系统配置。启动器 [start-local.ps1](start-local.ps1) 使用当前电脑的 E 盘 MySQL、本地测试库、已有前端依赖和 Maven，不创建或重置数据库。

1. 自动检查并按需启动 MySQL 23316 和 Vite 5173。若 8080 已占用，启动器会退出，避免误停其他程序。需要更换密钥时先在原后端窗口按 Ctrl+C。
2. 首次在隐藏输入提示下粘贴本地开发用的 DeepSeek 密钥。脚本只查询模型列表，确认有 deepseek-flash 后才用 Windows DPAPI 加密保存到 `%LOCALAPPDATA%\MoodDiary\flash.dpapi`。后续启动优先读取此文件。未保存时可临时复用当前终端的 AI_API_KEY，环境变量不会自动写入文件。认证失败可重输，直接回车跳过 AI。网络故障时保留原密钥，本次跳过 AI。
3. 等待前端代理的标签接口返回成功，脚本会打开 http://127.0.0.1:5173/ 。每次生成新的临时 JWT 密钥，重启后需重新登录。保留服务窗口，结束时分别按 Ctrl+C。

| 从项目根目录运行 | 作用 |
| --- | --- |
| `.\start.cmd -SetKey` | 单独设置或更换本地密钥，可在服务运行时使用。下次启动后端生效。 |
| `.\start.cmd -ForgetKey` | 删除本机密钥文件。不会撤销平台密钥、清除父终端环境变量或停止当前服务。 |
| `.\start.cmd -NoAI` | 本次跳过 AI，不读取密钥文件。 |
| `.\start.cmd -CheckOnly` | 检查依赖、端口和已运行的服务，不解密密钥。 |
| `.\start.cmd -NoBrowser` | 启动服务，不自动打开浏览器。 |

仅在自己的 Windows 账户下保存。共享同一 Windows 账号的程序也可能解密文件，公用电脑建议使用无 AI 模式。换电脑或换用户后重新输入。Render 后端单独配置生产密钥，不上传此文件。要发起真实分析，打开完整日记，点“开始分析”并确认发送正文。

### 手动启动

启动器默认用 `mvn.cmd -o spring-boot:run` 复用本地 Maven 缓存。换机或新增依赖后若缓存不完整，请先按下列步骤联网运行一次。离线选项只影响 Maven 依赖解析，不影响运行中的后端调用 DeepSeek。

仅供本机联调的 MySQL 9.5 实例使用 .local/data。12 月 25 日已核对 diary 账号对 mood_diary_test 的授权，包含下文列出的分析写入权限。请勿分享 .local 或把它提交到版本库。

终端一启动独立数据库，保持窗口打开。

```powershell
Set-Location .local
E:\bin\mysqld.exe --no-defaults --basedir=E:/ --datadir=./data --console --bind-address=127.0.0.1 --port=23316 --mysqlx=OFF
```

终端二按需启用 AI。在启动后端前，于同一 PowerShell 窗口执行下面这段，等出现提示后再粘贴密钥。只使用 deepseek-flash。跳过这段仍可使用基础记录功能。真实分析会产生 API 费用。

```powershell
$env:AI_BASE_URL = 'https://api.deepseek.com'
$env:AI_MODEL = 'deepseek-flash'
$key = Read-Host '输入 DeepSeek 密钥' -AsSecureString
try {
    $env:AI_API_KEY = [System.Net.NetworkCredential]::new('', $key).Password
} finally {
    $key.Dispose()
    Remove-Variable key
}
```

继续在终端二启动后端。新终端需要设置 JWT_SECRET，以下命令在没有配置时生成仅供本地使用的临时密钥。换机时也要在启动后端的同一终端配置。

```powershell
$env:DB_PORT='23316'
$env:DB_NAME='mood_diary_test'
$env:DB_USER='diary'
$env:DB_PASSWORD=Get-Content .local/app
if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $rng.GetBytes($bytes)
        $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
    } finally {
        $rng.Dispose()
    }
}
Set-Location backend
mvn spring-boot:run
```

终端三启动前端。

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
```

在各终端按 Ctrl+C 停止对应服务。

## 换机初始化

使用 Java 21、Maven、Node.js 24 和 MySQL 8.0.16 以上。新建空库 mood_diary，在 MySQL 客户端选中它后依次执行 sql/schema.sql、sql/init.sql。按实际情况设置 DB_USER、DB_PASSWORD，DB_NAME 默认 mood_diary，DB_PORT 默认 3306。跳过本机专用的数据库配置与 .local/app 读取步骤，保留 JWT_SECRET 设置，再启动前后端。

当前功能需要应用账号能够查询六张业务表，并具备以下写权限。只在目标开发库配置，不要使用管理员账号启动应用。

| 表 | 写权限 |
| --- | --- |
| sys_user | INSERT，以及对 nickname、password、status、update_time 的 UPDATE |
| diary | INSERT、DELETE，以及对 title、content、mood_type、mood_score、record_type、is_favorite、update_time 的 UPDATE |
| diary_tag | INSERT、DELETE |
| ai_analysis | INSERT、DELETE，以及对 emotions、reason、comfort、suggestions、update_time 的 UPDATE |
| mood_tag | 无 |
| weekly_report | INSERT、UPDATE、DELETE |

## 已有数据库升级

先备份并核对目标库。用应用账号执行 `SHOW GRANTS;` 检查列级写权限。用具备迁移权限的账号检查结构。

```sql
SELECT DATABASE();
SHOW TABLES LIKE 'weekly_report';
SHOW COLUMNS FROM diary LIKE 'is_favorite';
```

若缺少周报表，仅执行 [schema.sql](sql/schema.sql) 中的 `CREATE TABLE weekly_report` 语句。仅在缺少收藏列时执行以下语句。

```sql
ALTER TABLE diary ADD COLUMN is_favorite TINYINT NOT NULL DEFAULT 0
  COMMENT '是否收藏：0未收藏，1已收藏' AFTER record_type;
```

按上表补齐权限。若收藏时报 MySQL 1143，检查应用账号是否获得 `is_favorite` 的 UPDATE 权限。只在本机测试库、账号和主机均匹配时使用下例。

```sql
GRANT UPDATE (is_favorite) ON mood_diary_test.diary TO 'diary'@'localhost';
```

## 验证记录

- 从后端目录执行 `mvn.cmd -o package`，从前端目录执行 `npm.cmd run build`。12 月 30 日两项通过。新增的 3 项 AI 账号权限单元测试均已通过，Vite 提示部分构建文件较大。首次构建缺少缓存时去掉 `-o`。
- 使用两个虚构账号在独立 MySQL 库验证收藏。默认未收藏，重复收藏不改版本时间，组合筛选命中，跨账号操作返回 404，取消后原日记仍在。用户实测“只看收藏”显示两条。
- 内存路由验证访客、普通用户、管理员跳转。组件模拟覆盖查询失败、周报删除、表单重置、跨日和会话失效。Edge 已验证角色跳转、断网重试、收藏翻页、跨日切换与热力图联动。独立 MySQL 9.5 库已验证跨账号周报读删被拒、账号禁用后旧凭证失效及恢复演练。目标 MySQL 8 初始化与云端权限回归仍待验证。
