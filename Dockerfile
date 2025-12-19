# 多階段構建 - 構建階段
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# 複製 pom.xml 先，利用 Docker 緩存
COPY pom.xml .
RUN mvn dependency:go-offline

# 複製源代碼並構建
COPY src ./src
RUN mvn clean package -DskipTests

# 運行階段
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# 創建非 root 用戶
RUN addgroup -g 2000 appgroup && \
    adduser -D -u 1003 -G appgroup appuser

# 從構建階段複製 JAR
COPY --from=builder /build/target/*.jar app.jar

# 創建配置目錄
RUN mkdir -p /app/config && \
    chown -R appuser:appgroup /app

USER appuser

# 健康檢查
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/api/v1/health || exit 1

EXPOSE 8080

# 使用外部配置文件啟動
ENTRYPOINT ["java", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-Dspring.config.additional-location=file:/app/config/", \
    "-jar", \
    "app.jar"]
