package com.jycloud.api.user.config;

import com.jycloud.api.user.client.IAppClient;
import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.handler.TableColumnDataHandler;
import com.jycloud.api.user.handler.TableFieldHandlerService;
import com.jycloud.api.user.handler.TableUserService;
import com.jycloud.api.user.handler.impl.ClientNameHandlerImpl;
import com.jycloud.api.user.handler.impl.UserNameHandlerImpl;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import java.util.List;

/**
 * 表格字段翻译组件自动配置。
 */
@AutoConfiguration(after = {
        UserClientAutoConfiguration.class
})
@ConditionalOnClass(IUserClient.class)
@ConditionalOnBean({IUserClient.class, IAppClient.class})
public class TableFieldHandlerAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public TableUserService tableUserService(IUserClient userClient) {
        return new TableUserService(userClient);
    }

    @Bean
    @ConditionalOnMissingBean
    public UserNameHandlerImpl userNameHandlerImpl(IUserClient userClient) {
        return new UserNameHandlerImpl(userClient);
    }

    @Bean
    @ConditionalOnMissingBean
    public ClientNameHandlerImpl clientNameHandlerImpl(IAppClient appClient) {
        return new ClientNameHandlerImpl(appClient);
    }

    @Bean
    @ConditionalOnMissingBean
    public TableFieldHandlerService tableFieldHandlerService(
            List<TableColumnDataHandler> tableColumnDataHandlers) {
        return new TableFieldHandlerService(tableColumnDataHandlers);
    }
}
