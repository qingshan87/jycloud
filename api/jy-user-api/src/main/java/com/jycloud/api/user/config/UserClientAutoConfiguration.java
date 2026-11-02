package com.jycloud.api.user.config;

import com.jycloud.api.user.client.IAppClient;
import com.jycloud.api.user.client.IMenuClient;
import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.client.IUserShiroClient;
import com.jycloud.api.user.client.fallback.AppClientFallback;
import com.jycloud.api.user.client.fallback.MenuClientFallback;
import com.jycloud.api.user.client.fallback.UserClientFallback;
import com.jycloud.api.user.client.fallback.UserShiroClientFallback;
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
 * 用户中心 HTTP 客户端自动配置。
 *
 * <p>本配置在业务应用引入 {@code jy-user-api} 后自动生效，无需组件扫描即可注入
 * {@link IUserClient}、{@link IUserShiroClient}、{@link IMenuClient} 和
 * {@link IAppClient}：</p>
 *
 * <ul>
 *     <li>{@link IUserClient}：查询当前租户下的单个用户或批量用户，用于鉴权校验、
 *         日志字段翻译等场景；</li>
 *     <li>{@link IUserShiroClient}：查询用户角色、角色 ID、租户管理员角色和权限标识；</li>
 *     <li>{@link IMenuClient}：查询用户菜单、应用菜单树和菜单 ID；</li>
 *     <li>{@link IAppClient}：查询用户中心维护的应用及其展示信息。</li>
 * </ul>
 *
 * <p>所有面向 {@code jy-user} 服务的客户端共享同一个 {@link RestClient} 和
 * {@link HttpServiceProxyFactory}，
 * 避免重复创建连接资源。{@link RestClient.Builder} 上的
 * {@link LoadBalanced @LoadBalanced} 使默认地址 {@code http://jy-user} 通过
 * Nacos 服务发现和 Spring Cloud LoadBalancer 解析实例；请求头由
 * {@link UserContextRequestInterceptor} 透传，供下游恢复用户、租户和应用上下文。</p>
 *
 * <p>Bean 层分别使用对应的 Fallback 包裹原始代理，防止用户中心超时或异常直接中断
 * 业务主流程。其中角色、权限、菜单和应用查询失败返回空集合或空结果，保持 fail-close，
 * 绝不能因为用户中心不可用而误放行；用户查询失败返回标准失败响应，由调用方按业务语义处理。</p>
 *
 * <p>连接地址和超时通过 {@link UserClientProperties} 配置。为兼容既有部署，
 * 当前仍使用 {@code jy.user-authority.client.*} 前缀，例如：</p>
 *
 * <pre>{@code
 * jy:
 *   user-authority:
 *     client:
 *       base-url: http://jy-user
 *       connect-timeout: 5s
 *       read-timeout: 30s
 * }</pre>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({RestClient.class, LoadBalancerClient.class, UserContextRequestInterceptor.class})
@EnableConfigurationProperties(UserClientProperties.class)
public class UserClientAutoConfiguration {

    /**
     * 创建用户中心专用、带负载均衡能力的 RestClient 构建器。
     *
     * <p>使用独立 Bean 名称，避免与应用中其他远程客户端共享配置或相互覆盖。
     * 连接超时设置在 JDK HttpClient 上，读取超时设置在请求工厂上。</p>
     */
    @Bean
    @LoadBalanced
    @ConditionalOnMissingBean(name = "userClientRestClientBuilder")
    public RestClient.Builder userClientRestClientBuilder(
            UserClientProperties properties,
            UserContextRequestInterceptor requestInterceptor) {
        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(createRequestFactory(properties))
                .requestInterceptor(requestInterceptor);
    }

    /**
     * 构建用户中心 RestClient，供所有 jy-user 接口代理复用。
     */
    @Bean
    @ConditionalOnMissingBean(name = "userClientRestClient")
    public RestClient userClientRestClient(
            @Qualifier("userClientRestClientBuilder") RestClient.Builder builder) {
        return builder.build();
    }

    /**
     * 创建用户中心 HTTP 接口代理工厂。
     */
    @Bean
    @ConditionalOnMissingBean(name = "userClientHttpServiceProxyFactory")
    public HttpServiceProxyFactory userClientHttpServiceProxyFactory(
            @Qualifier("userClientRestClient") RestClient restClient) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();
    }

    /**
     * 用户信息客户端。
     *
     * <p>查询失败返回标准失败响应，不会抛出连接异常。</p>
     */
    @Bean
    @ConditionalOnMissingBean
    public IUserClient userClient(
            @Qualifier("userClientHttpServiceProxyFactory") HttpServiceProxyFactory proxyFactory) {
        return new UserClientFallback(proxyFactory.createClient(IUserClient.class));
    }

    /**
     * 用户角色与权限客户端。
     *
     * <p>失败时降级为空集合，权限校验必须保持 fail-close。</p>
     */
    @Bean
    @ConditionalOnMissingBean
    public IUserShiroClient userShiroClient(
            @Qualifier("userClientHttpServiceProxyFactory") HttpServiceProxyFactory proxyFactory) {
        return new UserShiroClientFallback(proxyFactory.createClient(IUserShiroClient.class));
    }

    /**
     * 用户菜单客户端。
     *
     * <p>失败时降级为空菜单，避免菜单服务故障影响业务接口整体可用性。</p>
     */
    @Bean
    @ConditionalOnMissingBean
    public IMenuClient menuClient(
            @Qualifier("userClientHttpServiceProxyFactory") HttpServiceProxyFactory proxyFactory) {
        return new MenuClientFallback(proxyFactory.createClient(IMenuClient.class));
    }

    /**
     * 应用信息客户端。
     *
     * <p>应用查询属于展示辅助能力，失败时返回空结果，不阻断业务主流程。</p>
     */
    @Bean
    @ConditionalOnMissingBean
    public IAppClient appClient(
            @Qualifier("userClientHttpServiceProxyFactory") HttpServiceProxyFactory proxyFactory) {
        return new AppClientFallback(proxyFactory.createClient(IAppClient.class));
    }

    /**
     * 创建基于 JDK HttpClient 的请求工厂。
     *
     * <p>连接超时设置在 HttpClient 上，读取超时设置在请求工厂上。</p>
     */
    private static ClientHttpRequestFactory createRequestFactory(UserClientProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());
        return requestFactory;
    }
}
