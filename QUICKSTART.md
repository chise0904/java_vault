# 快速開始指南

## 一鍵部署

### 1. 設置 Vault 機密（首次）

```bash
# 在 Vault Server 上執行
vault kv put secret/finance/database \
  url="jdbc:postgresql://db-server:5432/finance_db" \
  username="finance_user" \
  password="SecurePassword123!"

vault kv put secret/finance/api \
  key="prod-api-key-xyz789" \
  secret="prod-secret-abc456"
```

### 2. 啟動服務

```bash
cd /Users/chiaminlin/Downloads/JAVA_vault

# 構建並啟動
docker-compose up -d --build

# 查看日誌
docker-compose logs -f
```

### 3. 測試 API

```bash
# 健康檢查
curl http://localhost:8080/api/v1/health

# 查看配置
curl http://localhost:8080/api/v1/config | jq

# 查看資料庫配置
curl http://localhost:8080/api/v1/config/database | jq

# 查看 API 配置
curl http://localhost:8080/api/v1/config/api | jq


curl -X POST http://localhost:8080/actuator/refresh
```

## 可用端點

| 端點 | 方法 | 說明 |
|------|------|------|
| `/api/v1/health` | GET | 健康檢查 |
| `/api/v1/config` | GET | 所有配置 |
| `/api/v1/config/database` | GET | 資料庫配置 |
| `/api/v1/config/api` | GET | API 配置 |
| `/api/v1/config/all` | GET | 所有環境變數（調試） |

## 停止服務

```bash
docker-compose down
```

## 配置來源

- ✅ **application.yml**: 應用基本配置（環境、版本）
- ✅ **Vault**: 敏感機密（資料庫密碼、API 金鑰）
- ✅ **自動綁定**: Spring Boot `@ConfigurationProperties`

## 故障排除

### 應用無法訪問？

```bash
# 檢查容器狀態
docker-compose ps

# 查看日誌
docker-compose logs java-app
```

### 配置未更新？

```bash
# 檢查 Vault Agent 輸出
cat shared-secrets/application.properties

# 重啟應用
docker-compose restart java-app
```

### Vault Agent 錯誤？

```bash
# 查看 Vault Agent 日誌
docker-compose logs vault-agent

# 檢查憑證文件
ls -la certs/
```

詳細文檔請參考 [DEPLOYMENT.md](DEPLOYMENT.md)
