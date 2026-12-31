package com.jycloud.service.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Agent 模型接入运行时配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "jy-agent.model")
public class AgentModelProperties {

    /** 租户模型凭证加密主密钥，生产环境必须通过环境变量或配置中心注入。 */
    private String credentialSecret;

    /** 连接租户模型服务的超时时间。 */
    private Duration connectTimeout = Duration.ofSeconds(5);

    /** 模型连接测试请求超时时间。 */
    private Duration requestTimeout = Duration.ofSeconds(30);
}
