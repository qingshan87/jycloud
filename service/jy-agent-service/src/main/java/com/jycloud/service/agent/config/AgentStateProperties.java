package com.jycloud.service.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Agent 运行状态和分布式锁配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "jy-agent.state")
public class AgentStateProperties {

    /** Redis AgentState 保留时间。 */
    private Duration ttl = Duration.ofHours(24);

    /** 会话分布式锁租期。 */
    private Duration lockTimeout = Duration.ofSeconds(60);

    /** 分布式锁续期间隔。 */
    private Duration lockRenewInterval = Duration.ofSeconds(20);

    /** Redis Key 统一前缀。 */
    private String keyPrefix = "jy-agent";
}
