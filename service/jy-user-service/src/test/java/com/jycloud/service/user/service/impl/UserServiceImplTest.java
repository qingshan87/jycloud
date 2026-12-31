package com.jycloud.service.user.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jycloud.api.user.entity.User;
import com.jycloud.api.user.entity.UserTenant;
import com.jycloud.service.user.assemble.UserDetailAssembleService;
import com.jycloud.service.user.cache.DataScopeVersionCache;
import com.jycloud.service.user.cache.TokenCache;
import com.jycloud.service.user.cache.UserCache;
import com.jycloud.service.user.repository.mapper.UserMapper;
import com.jycloud.service.user.repository.mapper.UserTenantMapper;
import com.jycloud.service.user.service.UserTenantService;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final String TENANT_ID = "000001";

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                UserTenant.class);
    }

    @Mock
    private UserMapper userMapper;
    @Mock
    private UserTenantMapper userTenantMapper;
    @Mock
    private UserCache userCache;
    @Mock
    private TokenCache tokenCache;
    @Mock
    private UserTenantService userTenantService;
    @Mock
    private UserDetailAssembleService userDetailAssembleService;
    @Mock
    private DataScopeVersionCache dataScopeVersionCache;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(
                userCache,
                tokenCache,
                userTenantService,
                userDetailAssembleService,
                dataScopeVersionCache,
                userTenantMapper);
        ReflectionTestUtils.setField(service, "baseMapper", userMapper);
        LoginVal login = new LoginVal();
        login.setTenantId(TENANT_ID);
        login.setUserId("9");
        UserContext.set(login);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldDisableSelectedUsersAndClearTokens() {
        User user = user(11L, 1);
        mockBatchUsers(List.of(user));
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        int count = service.batchUpdateStatus(List.of(11L), 0);

        assertEquals(1, count);
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(userCaptor.capture());
        assertEquals(0, userCaptor.getValue().getStatus());
        verify(userCache).delUser(user);
        verify(userCache).cacheUser(user);
        verify(tokenCache).deleteToken("11");
        verify(dataScopeVersionCache).incr(TENANT_ID);
    }

    @Test
    void shouldResetPasswordsAndInvalidateSessions() {
        User user = user(11L, 1);
        mockBatchUsers(List.of(user));
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        int count = service.resetPassword(List.of(11L));

        assertEquals(1, count);
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(userCaptor.capture());
        assertNotEquals("old-password", userCaptor.getValue().getPassword());
        assertEquals(userCaptor.getValue().getPassword(), user.getPassword());
        verify(userCache).delUser(user);
        verify(tokenCache).deleteToken("11");
        verify(userCache).cacheUser(user);
    }

    @Test
    void shouldRejectDeletingUserAssociatedWithMultipleTenants() {
        User user = user(11L, 1);
        mockBatchUsers(List.of(user));
        when(userTenantMapper.selectAllByUserIds(List.of(11L)))
                .thenReturn(List.of(userTenant(11L, TENANT_ID), userTenant(11L, "000002")));

        assertThrows(SysException.class, () -> service.batchDeleteUsers(List.of(11L)));

        verify(userMapper, never()).deleteByIds(List.of(11L), 9L);
        verify(userCache, never()).delUser(user);
        verify(tokenCache, never()).deleteToken("11");
    }

    @Test
    void shouldDeleteUsersWhoseOnlyTenantIsCurrentTenant() {
        User user = user(11L, 1);
        mockBatchUsers(List.of(user));
        when(userTenantMapper.selectAllByUserIds(List.of(11L)))
                .thenReturn(List.of(userTenant(11L, TENANT_ID)));
        when(userMapper.deleteByIds(List.of(11L), 9L)).thenReturn(1);

        int count = service.batchDeleteUsers(List.of(11L));

        assertEquals(1, count);
        verify(userCache).delUser(user);
        verify(tokenCache).deleteToken("11");
        verify(userMapper).deleteByIds(List.of(11L), 9L);
        verify(dataScopeVersionCache).incr(TENANT_ID);
    }

    @Test
    void shouldRejectCurrentUserAndOversizedBatch() {
        LoginVal login = new LoginVal();
        login.setTenantId(TENANT_ID);
        login.setUserId("11");
        UserContext.set(login);

        assertThrows(SysException.class, () -> service.batchUpdateStatus(List.of(11L), 0));

        List<Long> userIds = IntStream.rangeClosed(1, 101)
                .mapToObj(Long::valueOf)
                .toList();
        assertThrows(SysException.class, () -> service.resetPassword(userIds));
        verify(userTenantService, never()).list(ArgumentMatchers.<Wrapper<UserTenant>>any());
    }

    private void mockBatchUsers(List<User> users) {
        when(userMapper.selectBatchIds(anyCollection())).thenReturn(users);
        List<UserTenant> activeRelations = users.stream()
                .map(user -> userTenant(user.getUserId(), TENANT_ID))
                .toList();
        when(userTenantService.list(ArgumentMatchers.<Wrapper<UserTenant>>any())).thenReturn(activeRelations);
    }

    private static User user(Long userId, Integer status) {
        User user = new User();
        user.setUserId(userId);
        user.setUsername("user" + userId);
        user.setPassword("old-password");
        user.setSalt("salt-" + userId);
        user.setStatus(status);
        return user;
    }

    private static UserTenant userTenant(Long userId, String tenantId) {
        UserTenant userTenant = new UserTenant();
        userTenant.setUserId(userId);
        userTenant.setTenantId(tenantId);
        userTenant.setStatus(1);
        return userTenant;
    }
}
