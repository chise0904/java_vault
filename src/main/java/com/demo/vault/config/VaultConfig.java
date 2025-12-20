package com.demo.vault.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.cloud.context.config.annotation.RefreshScope; // <--- 加入 Import

@Data
@Configuration
@ConfigurationProperties(prefix = "database")
@RefreshScope // <--- 關鍵！加上這個
public class VaultConfig {
    private String url;
    private String username;
    private String password;
}
