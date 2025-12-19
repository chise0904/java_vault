# Vault Demo API - 部署指南

## 專案架構

```
JAVA_vault/
├── src/
│   └── main/
│       ├── java/com/demo/vault/
│       │   ├── VaultDemoApplication.java      # 主程式
│       │   ├── config/
│       │   │   ├── VaultConfig.java           # 資料庫配置
│       │   │   └── ApiConfig.java             # API 配置
│       │   └── controller/
│       │       └── VaultDemoController.java   # API 端點
│       └── resources/
│           └── application.yml                 # 預設配置
├── config/
│   ├── agent-config.hcl                       # Vault Agent 配置
│   └── template/
│       └── application.properties.tmpl        # Vault 模板
├── shared-secrets/                            # Vault Agent 輸出目錄
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

## 配置來源說明

### 1. application.yml（預設值）
- `app.env`: 環境標識
- `app.version`: 版本號
- `database.*`: 預設資料庫配置（會被 Vault 覆蓋）
- `api.*`: 預設 API 配置（會被 Vault 覆蓋）

### 2. Vault（動態機密）
通過 Vault Agent 從以下路徑讀取：
- `secret/data/finance/database`: 資料庫機密
  - `url`
  - `username`
  - `password`
- `secret/data/finance/api`: API 機密
  - `key`
  - `secret`

### 3. 配置優先級
```
Vault (application.properties) > application.yml
```

## 前置準備

### 1. 在 Vault Server 中設置機密

```bash
# 設置資料庫機密
vault kv put secret/finance/database \
  url="jdbc:postgresql://db-server:5432/finance_db" \
  username="finance_user" \
  password="SecurePassword123!"

# 設置 API 機密
vault kv put secret/finance/api \
  key="prod-api-key-xyz789" \
  secret="prod-secret-abc456"
```

### 2. 驗證機密已設置

```bash
vault kv get secret/finance/database
vault kv get secret/finance/api
```

### 3. 確保憑證文件存在

```bash
# 檢查目錄結構
ls -la config/
ls -la certs/
ls -la creds/

# 應該包含：
# - config/agent-config.hcl
# - config/template/application.properties.tmpl
# - certs/client-cert.pem
# - certs/client-key.pem
# - certs/ca.pem
```

## 部署步驟

### 1. 構建 Docker 映像

```bash
cd /Users/chiaminlin/Downloads/JAVA_vault

# 構建映像
docker-compose build

# 查看構建的映像
docker images | grep vault-demo-api
```

### 2. 啟動服務

```bash
# 啟動所有服務
docker-compose up -d

# 查看日誌
docker-compose logs -f

# 查看 Vault Agent 日誌
docker-compose logs -f vault-agent

# 查看 Java App 日誌
docker-compose logs -f java-app
```

### 3. 驗證部署

#### 檢查容器狀態
```bash
docker-compose ps
```

預期輸出：
```
NAME              IMAGE                    STATUS
vault-agent       hashicorp/vault:1.13.3   Up
vault-demo-api    vault-demo-api:latest    Up (healthy)
```

#### 檢查 Vault Agent 是否成功生成配置
```bash
# 查看生成的配置文件
cat shared-secrets/application.properties

# 應該看到類似內容：
# database.url=jdbc:postgresql://db-server:5432/finance_db
# database.username=finance_user
# database.password=SecurePassword123!
# api.key=prod-api-key-xyz789
# api.secret=prod-secret-abc456
```

## API 測試

### 1. 健康檢查

```bash
curl http://localhost:8080/api/v1/health
```

預期響應：
```json
{
  "status": "UP",
  "timestamp": "2024-01-15T10:30:00",
  "application": "Vault Demo API",
  "version": "1.0.0"
}
```

### 2. 查看所有配置

```bash
curl http://localhost:8080/api/v1/config | jq
```

預期響應：
```json
{
  "application": {
    "environment": "local",
    "version": "1.0.0",
    "name": "vault-demo-api"
  },
  "database": {
    "url": "jdbc:postgresql://db-server:5432/finance_db",
    "username": "finance_user",
    "password": "Se****23!"
  },
  "api": {
    "key": "prod-api-key-xyz789",
    "secret": "pr****56"
  },
  "timestamp": "2024-01-15T10:30:00",
  "message": "Configuration loaded successfully from Vault and application.yml"
}
```

### 3. 查看資料庫配置

```bash
curl http://localhost:8080/api/v1/config/database | jq
```

### 4. 查看 API 配置

```bash
curl http://localhost:8080/api/v1/config/api | jq
```

### 5. 查看所有環境變數（調試用）

```bash
curl http://localhost:8080/api/v1/config/all | jq
```

## 驗證 Vault 集成

### 測試配置熱更新

1. 更新 Vault 中的機密：
```bash
vault kv put secret/finance/database \
  url="jdbc:postgresql://new-db:5432/finance_db" \
  username="new_user" \
  password="NewPassword456!"
```

2. Vault Agent 會自動檢測變化並重新生成配置文件

3. 重啟應用以加載新配置：
```bash
docker-compose restart java-app
```

4. 驗證新配置：
```bash
curl http://localhost:8080/api/v1/config/database | jq
```

## 故障排除

### 1. 應用無法啟動

檢查日誌：
```bash
docker-compose logs java-app
```

常見問題：
- 配置文件未生成 → 檢查 Vault Agent 日誌
- 端口衝突 → 修改 docker-compose.yml 中的端口映射

### 2. Vault Agent 無法連接

```bash
docker-compose logs vault-agent
```

檢查項目：
- Vault Server 地址是否正確（extra_hosts）
- 憑證文件是否存在且有效
- 網絡連接是否正常

### 3. 配置文件未生成

```bash
# 檢查共享目錄
ls -la shared-secrets/

# 檢查 Vault Agent 配置
docker exec vault-agent cat /vault/config/agent-config.hcl

# 檢查模板文件
docker exec vault-agent cat /vault/config/template/application.properties.tmpl
```

### 4. 配置未被應用讀取

```bash
# 檢查應用容器中的配置文件
docker exec vault-demo-api cat /app/config/application.properties

# 檢查文件權限
docker exec vault-demo-api ls -la /app/config/
```

## 停止和清理

```bash
# 停止服務
docker-compose down

# 停止並刪除卷
docker-compose down -v

# 刪除映像
docker rmi vault-demo-api:latest
```

## 生產環境建議

1. **配置管理**：
   - 使用環境變數注入敏感配置
   - 分離開發/測試/生產環境配置

2. **安全性**：
   - 定期輪換 Vault 憑證
   - 使用更安全的認證方法（如 Kubernetes Auth）
   - 啟用 TLS 加密

3. **監控**：
   - 集成 Prometheus + Grafana
   - 配置告警規則
   - 記錄配置更新事件

4. **高可用性**：
   - 多實例部署
   - 健康檢查和自動重啟
   - 負載均衡

## 技術特點

### Spring Boot 配置加載機制

1. **配置優先級**（從高到低）：
   - 命令行參數
   - 外部配置文件（`/app/config/application.properties`）
   - 內部配置文件（`application.yml`）
   - 預設值

2. **`@ConfigurationProperties` 自動綁定**：
   - Spring Boot 自動掃描並綁定配置到 Java Bean
   - 支援複雜對象和列表
   - 提供類型安全和驗證

3. **配置文件位置**：
```
-Dspring.config.additional-location=file:/app/config/
```
告訴 Spring Boot 從外部目錄加載額外配置。

### 為什麼不需要 Spring Cloud Vault？

這個 Demo 使用 **Vault Agent + 配置文件注入** 的方式，優點：

1. **簡單性**：無需額外的 Spring Cloud 依賴
2. **解耦**：應用不需要直接連接 Vault
3. **安全性**：應用無需 Vault 憑證
4. **穩定性**：配置文件緩存，Vault 故障不影響應用啟動
5. **通用性**：適用於任何讀取配置文件的應用

## 架構流程

```
┌──────────────┐         ┌─────────────┐         ┌──────────────┐
│ Vault Server │────────>│ Vault Agent │────────>│  Java App    │
│              │  Cert   │             │  File   │              │
│ secret/data/ │  Auth   │  Template   │  Inject │  Spring Boot │
│  finance/*   │         │   Render    │         │  @ConfigProps│
└──────────────┘         └─────────────┘         └──────────────┘
```

1. Vault Agent 使用憑證認證到 Vault Server
2. 定期拉取 `secret/finance/database` 和 `secret/finance/api`
3. 渲染模板生成 `application.properties`
4. Java 應用啟動時讀取該文件
5. Spring Boot 自動綁定到 `@ConfigurationProperties` Bean

## 下一步

- 添加更多業務 API 端點
- 集成實際資料庫連接
- 實作配置熱重載（Spring Cloud Bus）
- 添加單元測試和集成測試
- 配置 CI/CD 流程
