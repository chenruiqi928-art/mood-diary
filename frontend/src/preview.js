export const moods = ['开心', '平静', '兴奋', '难过', '焦虑', '生气', '疲惫', '迷茫']

// 用东八区的年月日作为分组键，跨月时仍能按天排序。
export function dayKey(time = Date.now()) {
  return new Date(time + 8 * 3600000).toISOString().slice(0, 10)
}

// 记录时间已经转换为毫秒时间戳，按东八区显示时分，避免依赖设备时区。
export function clock(time) {
  return new Date(time + 8 * 3600000).toISOString().slice(11, 16)
}

// 仅在页面内生成虚构记录，不读写用户的浏览器存储。
export function examples() {
  const now = Date.now()
  const midnight = Date.parse(dayKey() + 'T00:00:00+08:00')
  return [
    [0, 8, '晚风和喜欢的歌', '散步时听到一首喜欢的歌，连脚步都轻快了。', '娱乐'],
    [1, 7, '给自己留一点空白', '在窗边看了一会儿书。', '学习'],
    [2, 9, '和朋友一起去骑行', '终于骑完了湖边一整圈！', '运动'],
    [6, 5, '忙碌的一天', '今天想早点休息。', '工作'],
    [0, 8, '久违的阳光', '阳台的小花开了。', '天气'],
    [1, 6, '', '', '睡眠'],
    [3, 4, '下雨天', '有点想家。', '家庭']
  ].map(([mood, score, title, body, tag], i) => ({
    mood,
    score,
    title,
    body,
    tags: [tag],
    time: i ? midnight - i * 86400000 + (16 + (i % 4)) * 3600000 + 1320000 : now
  }))
}
