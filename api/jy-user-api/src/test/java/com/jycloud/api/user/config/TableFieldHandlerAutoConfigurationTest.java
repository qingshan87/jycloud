package com.jycloud.api.user.config;

import com.jycloud.api.user.client.IAppClient;
import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.handler.TableFieldHandlerService;
import com.jycloud.api.user.handler.TableUserService;
import com.jycloud.api.user.handler.impl.ClientNameHandlerImpl;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class TableFieldHandlerAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(TableFieldHandlerAutoConfiguration.class))
            .withBean(IUserClient.class, () -> mock(IUserClient.class))
            .withBean(IAppClient.class, () -> mock(IAppClient.class));

    @Test
    void shouldRegisterHandlerServices() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(TableUserService.class);
            assertThat(context).hasSingleBean(TableFieldHandlerService.class);
            assertThat(context).hasSingleBean(ClientNameHandlerImpl.class);
        });
    }
}
