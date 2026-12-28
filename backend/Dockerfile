# 第一阶段：编译项目
FROM maven:3.9-eclipse-temurin-21 AS builder

# 设置工作目录
WORKDIR /app

# 复制 Maven 配置文件
COPY pom.xml .

# 复制 Maven 镜像源配置
COPY settings.xml .

# 复制项目源码
COPY src ./src

# 编译并打包项目
RUN mvn -B -s settings.xml clean package -DskipTests


# 第二阶段：运行项目
FROM eclipse-temurin:21-jre

# 设置工作目录
WORKDIR /app

# 从编译阶段复制生成的 JAR 文件
COPY --from=builder /app/target/*.jar app.jar

# 设置东八区时区
ENV TZ=Asia/Shanghai

# 声明服务端口
EXPOSE 10000

# 使用非 root 用户运行
USER 10001

# 启动 Spring Boot
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60.0", "-jar", "app.jar"]