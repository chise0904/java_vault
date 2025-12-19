# Vault Demo API

Demo project for HashiCorp Vault integration with Spring Boot

## 專案簡介

這是一個展示 Spring Boot 應用如何通過 Vault Agent 從 HashiCorp Vault 讀取機密配置的最小化示例。

### 核心功能

- ✅ 從 Vault 動態讀取資料庫配置
- ✅ 從 Vault 動態讀取 API 金鑰
- ✅ 展示配置優先級（Vault > application.yml）
- ✅ 提供 RESTful API 查看配置狀態
- ✅ Docker Compose 一鍵部署
- ✅ 健康檢查和容器管理

## 技術棧

- **Spring Boot 3.2.0** - Java 應用框架
- **Java 17** - JDK 版本
- **HashiCorp Vault 1.13.3** - 機密管理
- **Vault Agent** - 自動機密注入
- **Docker & Docker Compose** - 容器化部署
- **Maven** - 構建工具

## 快速開始

詳細說明請參考 [QUICKSTART.md](QUICKSTART.md)

```bash
# 1. 設置 Vault 機密
vault kv put secret/finance/database url="..." username="..." password="..."
vault kv put secret/finance/api key="..." secret="..."

# 2. 啟動服務
docker-compose up -d --build

# 3. 測試 API
curl http://localhost:8080/api/v1/config | jq
```

## API 端點

| 端點 | 說明 | 示例響應 |
|------|------|----------|
| `GET /api/v1/health` | 健康檢查 | `{"status": "UP"}` |
| `GET /api/v1/config` | 所有配置 | 應用、資料庫、API 配置 |
| `GET /api/v1/config/database` | 資料庫配置 | 從 Vault 讀取的資料庫連接資訊 |
| `GET /api/v1/config/api` | API 配置 | 從 Vault 讀取的 API 金鑰 |
| `GET /api/v1/config/all` | 所有環境變數 | 調試用，顯示所有配置來源 |

## 架構說明

```
┌──────────────┐         ┌─────────────┐         ┌──────────────┐
│ Vault Server │────────>│ Vault Agent │────────>│  Java App    │
│              │  Cert   │             │  File   │              │
│ secret/data/ │  Auth   │  Template   │  Inject │  Spring Boot │
│  finance/*   │         │   Render    │         │  @ConfigProps│
└──────────────┘         └─────────────┘         └──────────────┘
```

1. **Vault Server**: 存儲機密（資料庫密碼、API 金鑰）
2. **Vault Agent**: 自動拉取機密並生成配置文件
3. **Java App**: 讀取配置文件，自動綁定到 Spring Bean

## 配置來源優先級

```
Vault (application.properties) > application.yml > 預設值
```

- **application.yml**: 基本配置（環境、版本號）
- **Vault**: 敏感機密（密碼、金鑰）
- **預設值**: 開發環境默認值

## 項目結構

```
JAVA_vault/
├── src/main/java/com/demo/vault/
│   ├── VaultDemoApplication.java      # 主程式
│   ├── config/
│   │   ├── VaultConfig.java           # 資料庫配置綁定
│   │   └── ApiConfig.java             # API 配置綁定
│   └── controller/
│       └── VaultDemoController.java   # REST API
├── src/main/resources/
│   └── application.yml                # 預設配置
├── config/
│   ├── agent-config.hcl               # Vault Agent 配置
│   └── template/
│       └── application.properties.tmpl # Vault 模板
├── Dockerfile                         # 多階段構建
├── docker-compose.yml                 # 容器編排
├── DEPLOYMENT.md                      # 完整部署指南
└── QUICKSTART.md                      # 快速開始指南
```

## 部署指南

詳細部署說明請參考 [DEPLOYMENT.md](DEPLOYMENT.md)

### 前置要求

- Docker & Docker Compose
- Vault Server（已配置並運行）
- Vault 憑證文件（client-cert.pem, client-key.pem, ca.pem）

### 環境準備

```bash
# 確保目錄結構正確
mkdir -p config/template certs creds shared-secrets

# 放置 Vault 憑證
cp /path/to/client-cert.pem certs/
cp /path/to/client-key.pem certs/
cp /path/to/ca.pem certs/
```

### 構建和運行

```bash
# 構建 Docker 映像
docker-compose build

# 啟動所有服務
docker-compose up -d

# 查看日誌
docker-compose logs -f java-app
```

### 驗證部署

```bash
# 檢查容器狀態
docker-compose ps

# 檢查配置文件生成
cat shared-secrets/application.properties

# 測試 API
curl http://localhost:8080/api/v1/health
curl http://localhost:8080/api/v1/config | jq
```

## 故障排除

### 應用無法啟動

```bash
# 檢查 Java 應用日誌
docker-compose logs java-app

# 檢查配置文件是否生成
ls -la shared-secrets/
```

### Vault Agent 無法連接

```bash
# 檢查 Vault Agent 日誌
docker-compose logs vault-agent

# 驗證憑證文件
ls -la certs/
```

### 配置未更新

```bash
# 重啟 Vault Agent
docker-compose restart vault-agent

# 重啟應用
docker-compose restart java-app
```

## 配置熱更新

```bash
# 1. 更新 Vault 機密
vault kv put secret/finance/database password="NewPassword"

# 2. Vault Agent 自動檢測並更新文件

# 3. 重啟應用加載新配置
docker-compose restart java-app

# 4. 驗證
curl http://localhost:8080/api/v1/config/database | jq
```

## 開發指南

### 本地運行（不使用 Docker）

```bash
# 構建項目
mvn clean package

# 創建配置文件（手動模擬 Vault Agent 輸出）
cat > config/application.properties <<EOF
database.url=jdbc:postgresql://localhost:5432/test
database.username=testuser
database.password=testpass
api.key=test-key
api.secret=test-secret
EOF

# 運行應用
java -Dspring.config.additional-location=file:./config/ -jar target/*.jar
```

### 添加新的配置項

1. 在 Vault 中添加機密
2. 更新 `config/template/application.properties.tmpl`
3. 創建對應的 `@ConfigurationProperties` 類
4. 在 Controller 中注入並使用

## 安全建議

- ✅ 使用最小權限原則配置 Vault Policy
- ✅ 定期輪換 Vault 憑證和機密
- ✅ 啟用 Vault Audit Log
- ✅ 使用 HTTPS 加密通信
- ✅ 密碼顯示時進行遮蔽處理
- ✅ 生產環境禁用 `/config/all` 端點

## License

MIT License

## 相關資源

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [HashiCorp Vault Documentation](https://developer.hashicorp.com/vault)
- [Vault Agent](https://developer.hashicorp.com/vault/docs/agent)
- [Spring Configuration Properties](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.external-config)
