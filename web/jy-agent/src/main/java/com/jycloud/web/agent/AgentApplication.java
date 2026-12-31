package com.jycloud.web.agent;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 企业 Agent 平台启动类。
 */
@MapperScan("com.jycloud.**.mapper")
@ComponentScan({"com.jycloud.web.agent", "com.jycloud.service", "com.jycloud.tool"})
@EnableDiscoveryClient
@EnableAsync
@SpringBootApplication
public class AgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgentApplication.class, args);
    }
}
