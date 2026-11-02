package com.jycloud.api.user.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 用户中心 HTTP 客户端配置。
 *
 * <p>保留原 {@code jy.user-authority.client.*} 前缀，避免已有部署配置失效。</p>
 */
@Data
@ConfigurationProperties(prefix = "jy.user-authority.client")
public class UserClientProperties {

    private String baseUrl = "http://jy-user";

    private Duration connectTimeout = Duration.ofSeconds(5);

    private Duration readTimeout = Duration.ofSeconds(30);
}
