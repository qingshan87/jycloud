package com.jycloud.api.mcp.config;

import com.jycloud.api.mcp.client.IMcpToolClient;
import com.jycloud.api.mcp.client.fallback.McpToolClientFallback;
import com.jycloud.tool.http.UserContextRequestInterceptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.net.http.HttpClient;

/**
 * MCP 工具内部客户端自动配置。
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({RestClient.class, LoadBalancerClient.class, UserContextRequestInterceptor.class})
@EnableConfigurationProperties(McpToolClientProperties.class)
public class McpToolClientAutoConfiguration {

    @Bean
    @LoadBalanced
    @ConditionalOnMissingBean(name = "mcpToolClientRestClientBuilder")
    public RestClient.Builder mcpToolClientRestClientBuilder(
            McpToolClientProperties properties,
            UserContextRequestInterceptor requestInterceptor) {
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(createRequestFactory(properties))
                .requestInterceptor(requestInterceptor);
    }

    @Bean
    @ConditionalOnMissingBean(name = "mcpToolClientRestClient")
    public RestClient mcpToolClientRestClient(
            @Qualifier("mcpToolClientRestClientBuilder") RestClient.Builder builder) {
        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean
    public IMcpToolClient mcpToolClient(RestClient mcpToolClientRestClient) {
        HttpServiceProxyFactory proxyFactory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(mcpToolClientRestClient))
                .build();
        return new McpToolClientFallback(proxyFactory.createClient(IMcpToolClient.class));
    }

    private static ClientHttpRequestFactory createRequestFactory(McpToolClientProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());
        return requestFactory;
    }
}
