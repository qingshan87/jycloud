package com.jycloud.service.mcp.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.mcp.dto.McpApiKeyCreateDTO;
import com.jycloud.api.mcp.dto.McpApiKeyQueryDTO;
import com.jycloud.api.mcp.entity.McpUserApiKey;
import com.jycloud.api.mcp.vo.McpApiKeyIdentityVO;
import com.jycloud.api.mcp.vo.McpUserApiKeySecretVo;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.TableFieldHandlerService;
import com.jycloud.service.mcp.cache.McpUserApiKeyCache;
import com.jycloud.service.mcp.config.McpProperties;
import com.jycloud.service.mcp.repository.mapper.McpUserApiKeyMapper;
import com.jycloud.service.mcp.support.McpApiKeyCipher;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class McpUserApiKeyServiceImplTest {

    private static final String TENANT_ID = "000001";
    private static final String API_KEY = "jymk_0123456789abcdef0123456789abcdef";

    @Mock
    private McpUserApiKeyMapper mapper;
    @Mock
    private McpUserApiKeyCache cache;
    @Mock
    private TableFieldHandlerService tableFieldHandlerService;
    @Mock
    private McpUserApiKeyUsageRecorder usageRecorder;

    private McpUserApiKeyServiceImpl service;
    private McpApiKeyCipher cipher;
    private String keyHash;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), McpUserApiKey.class);
        McpProperties properties = new McpProperties();
        properties.setApiKeySecret("unit-test-secret");
        cipher = new McpApiKeyCipher(properties);
        keyHash = cipher.sha256(API_KEY);
        service = new McpUserApiKeyServiceImpl(
                cache, cipher, tableFieldHandlerService, usageRecorder);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);

        LoginVal login = new LoginVal();
        login.setUserId("9");
        login.setTenantId(TENANT_ID);
        UserContext.set(login);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldVerifyKeyThroughHashLookupAndReturnRealUsername() {
        McpUserApiKey entity = enabledKey(1001L, LocalDateTime.now().plusHours(1));
        entity.setUsername("zhangsan");
        when(cache.get(keyHash, McpUserApiKey.class)).thenReturn(null);
        when(mapper.selectByKeyHash(keyHash)).thenReturn(entity);

        McpApiKeyIdentityVO identity = service.verify(API_KEY);

        assertNotNull(identity);
        assertEquals(1001L, identity.getId());
        assertEquals(1001L, identity.getUserId());
        assertEquals("zhangsan", identity.getUserName());
        assertEquals(TENANT_ID, identity.getTenantId());
        verify(cache).set(keyHash, entity);
        verify(usageRecorder).updateLastUsed(entity);
    }

    @Test
    void shouldRejectExpiredKeyWithoutQueryingUserService() {
        McpUserApiKey entity = enabledKey(1002L, LocalDateTime.now().minusSeconds(1));
        when(cache.get(keyHash, McpUserApiKey.class)).thenReturn(entity);

        assertNull(service.verify(API_KEY));
        verify(usageRecorder, never()).updateLastUsed(any());
    }

    @Test
    void shouldFillRealnameInPageResult() throws Exception {
        McpUserApiKey first = enabledKey(1001L, null);
        McpUserApiKey second = enabledKey(1002L, null);
        second.setUserId(1002L);
        Page<McpUserApiKey> queryResult = new Page<>(1, 10, 2);
        queryResult.setRecords(List.of(first, second));
        when(mapper.selectPage(any(Page.class), any())).thenReturn(queryResult);
        doAnswer(invocation -> {
            List<McpUserApiKey> records = invocation.getArgument(0);
            records.forEach(record -> record.setRealname("用户" + record.getUserId()));
            return null;
        }).when(tableFieldHandlerService).handleData(
                anyList(), any(TableFieldMapDto.class), any(TableFieldMapDto.class));

        var result = service.pageByCondition(new McpApiKeyQueryDTO());

        assertEquals("用户1001", result.getRecords().get(0).getRealname());
        assertEquals("用户1002", result.getRecords().get(1).getRealname());
        verify(tableFieldHandlerService).handleData(
                anyList(), any(TableFieldMapDto.class), any(TableFieldMapDto.class));
    }

    @Test
    void shouldCreateKeyForActiveTenantUser() {
        McpApiKeyCreateDTO dto = new McpApiKeyCreateDTO();
        dto.setUserId(1001L);
        dto.setKeyName("  Codex  ");
        when(mapper.insert(any(McpUserApiKey.class))).thenReturn(1);

        McpUserApiKeySecretVo result = service.createApiKey(dto);

        ArgumentCaptor<McpUserApiKey> captor = ArgumentCaptor.forClass(McpUserApiKey.class);
        verify(mapper).insert(captor.capture());
        McpUserApiKey saved = captor.getValue();
        assertTrue(result.getApiKey().matches("^jymk_[0-9a-f]{32}$"));
        assertEquals("  Codex  ", saved.getKeyName());
        assertEquals(1, saved.getStatus());
        assertEquals(64, saved.getKeyHash().length());
        assertNotEquals(result.getApiKey(), saved.getKeyCipher());
        assertEquals(result.getApiKey(), cipher.decrypt(saved.getKeyCipher()));
    }



    @Test
    void shouldRenewFiniteKeyToLongTermAndClearCache() {
        McpUserApiKey entity = enabledKey(1004L, LocalDateTime.now().plusDays(1));
        when(mapper.selectById(1004L)).thenReturn(entity);
        when(mapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);

        service.renew(1004L, null);

        verify(mapper).update(isNull(), any(LambdaUpdateWrapper.class));
        verify(cache).delete(entity.getKeyHash());
    }

    @Test
    void shouldAddExpirationToLongTermKeyAndClearCache() {
        McpUserApiKey entity = enabledKey(1005L, null);
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(1);
        when(mapper.selectById(1005L)).thenReturn(entity);
        when(mapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);

        service.renew(1005L, expiresAt);

        verify(mapper).update(isNull(), any(LambdaUpdateWrapper.class));
        verify(cache).delete(entity.getKeyHash());
    }

    private McpUserApiKey enabledKey(Long id, LocalDateTime expiresAt) {
        McpUserApiKey entity = new McpUserApiKey();
        entity.setId(id);
        entity.setUserId(1001L);
        entity.setTenantId(TENANT_ID);
        entity.setKeyHash(keyHash);
        entity.setStatus(1);
        entity.setExpiresAt(expiresAt);
        return entity;
    }

}
