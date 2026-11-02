package com.jycloud.web.mcp.config;

import com.jycloud.service.mcp.config.McpProperties;
import com.jycloud.tool.http.UserContextRequestInterceptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
public class McpUpstreamClientConfig {

    @Bean
    @LoadBalanced
    @Qualifier("mcpInternalRestClientBuilder")
    public RestClient.Builder mcpInternalRestClientBuilder(
            McpProperties properties,
            UserContextRequestInterceptor userContextRequestInterceptor) {
        return RestClient.builder()
                .requestFactory(requestFactory(properties))
                .requestInterceptor(userContextRequestInterceptor);
    }

    @Bean
    @Qualifier("mcpExternalRestClientBuilder")
    public RestClient.Builder mcpExternalRestClientBuilder(McpProperties properties) {
        return RestClient.builder().requestFactory(requestFactory(properties));
    }

    private JdkClientHttpRequestFactory requestFactory(McpProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getUpstream().getConnectTimeout())
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(properties.getUpstream().getReadTimeout());
        return factory;
    }
}
