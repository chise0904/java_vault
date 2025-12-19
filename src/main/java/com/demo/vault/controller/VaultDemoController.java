package com.demo.vault.controller;

import com.demo.vault.config.ApiConfig;
import com.demo.vault.config.VaultConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.cloud.context.config.annotation.RefreshScope;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@RefreshScope
public class VaultDemoController {

    private final VaultConfig vaultConfig;
    private final ApiConfig apiConfig;
    private final Environment env;

    @Value("${app.env}")
    private String appEnv;

    @Value("${app.version}")
    private String appVersion;

    /**
     * 健康檢查端點
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("timestamp", LocalDateTime.now());
        response.put("application", "Vault Demo API");
        response.put("version", appVersion);
        return response;
    }

    /**
     * 展示所有從 Vault 和 application.yml 讀取的配置
     */
    @GetMapping("/config")
    public Map<String, Object> getConfig() {
        Map<String, Object> response = new HashMap<>();

        // 應用基本資訊
        Map<String, String> appInfo = new HashMap<>();
        appInfo.put("environment", appEnv);
        appInfo.put("version", appVersion);
        appInfo.put("name", env.getProperty("spring.application.name"));
        response.put("application", appInfo);

        // 資料庫配置（從 Vault 讀取）
        Map<String, String> dbConfig = new HashMap<>();
        dbConfig.put("url", vaultConfig.getUrl());
        dbConfig.put("username", vaultConfig.getUsername());
        dbConfig.put("password", maskPassword(vaultConfig.getPassword()));
        response.put("database", dbConfig);

        // API 配置（從 Vault 讀取）
        Map<String, String> apiConfigMap = new HashMap<>();
        apiConfigMap.put("key", apiConfig.getKey());
        apiConfigMap.put("secret", maskPassword(apiConfig.getSecret()));
        response.put("api", apiConfigMap);

        response.put("timestamp", LocalDateTime.now());
        response.put("message", "Configuration loaded successfully from Vault and application.yml");

        return response;
    }

    /**
     * 展示資料庫配置
     */
    @GetMapping("/config/database")
    public Map<String, Object> getDatabaseConfig() {
        Map<String, Object> response = new HashMap<>();
        response.put("url", vaultConfig.getUrl());
        response.put("username", vaultConfig.getUsername());
        response.put("password", maskPassword(vaultConfig.getPassword()));
        response.put("source", "Vault");
        response.put("timestamp", LocalDateTime.now());
        return response;
    }

    /**
     * 展示 API 配置
     */
    @GetMapping("/config/api")
    public Map<String, Object> getApiConfig() {
        Map<String, Object> response = new HashMap<>();
        response.put("key", apiConfig.getKey());
        response.put("secret", maskPassword(apiConfig.getSecret()));
        response.put("source", "Vault");
        response.put("timestamp", LocalDateTime.now());
        return response;
    }

    /**
     * 展示所有環境變數（用於調試）
     */
    @GetMapping("/config/all")
    public Map<String, Object> getAllConfig() {
        Map<String, Object> response = new HashMap<>();

        // 從 Environment 讀取所有配置
        response.put("database.url", env.getProperty("database.url"));
        response.put("database.username", env.getProperty("database.username"));
        response.put("database.password", maskPassword(env.getProperty("database.password")));
        response.put("api.key", env.getProperty("api.key"));
        response.put("api.secret", maskPassword(env.getProperty("api.secret")));
        response.put("app.env", env.getProperty("app.env"));
        response.put("app.version", env.getProperty("app.version"));

        response.put("timestamp", LocalDateTime.now());
        return response;
    }

    /**
     * 遮蔽密碼顯示
     */
    private String maskPassword(String password) {
        if (password == null || password.length() <= 4) {
            return "****";
        }
        return password.substring(0, 2) + "****" + password.substring(password.length() - 2);
    }
}
