package com.jycloud.service.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.user.dto.RoleQueryDTO;
import com.jycloud.api.user.entity.Role;
import com.jycloud.api.user.entity.Tenant;
import com.jycloud.api.user.vo.RoleVO;
import com.jycloud.service.user.cache.DataScopeVersionCache;
import com.jycloud.service.user.cache.PermissionVersionCache;
import com.jycloud.service.user.cache.TenantMenuCache;
import com.jycloud.service.user.repository.mapper.DataScopeRuleMapper;
import com.jycloud.service.user.repository.mapper.RoleMapper;
import com.jycloud.service.user.repository.mapper.TenantMapper;
import com.jycloud.service.user.service.RoleMenuService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                Tenant.class);
    }

    @Mock
    private RoleMapper roleMapper;
    @Mock
    private RoleMenuService roleMenuService;
    @Mock
    private TenantMenuCache tenantMenuCache;
    @Mock
    private PermissionVersionCache permissionVersionCache;
    @Mock
    private DataScopeVersionCache dataScopeVersionCache;
    @Mock
    private DataScopeRuleMapper dataScopeRuleMapper;
    @Mock
    private TenantMapper tenantMapper;

    private RoleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RoleServiceImpl(
                roleMenuService,
                tenantMenuCache,
                permissionVersionCache,
                dataScopeVersionCache,
                dataScopeRuleMapper,
                tenantMapper);
        ReflectionTestUtils.setField(service, "baseMapper", roleMapper);
    }

    @Test
    void shouldFillTenantNameWhenPageDoesNotFilterTenant() {
        Role role = new Role();
        role.setRoleId(10L);
        role.setTenantId("000001");
        when(roleMapper.selectPage(any(Page.class), ArgumentMatchers.<Wrapper<Role>>any()))
                .thenAnswer(invocation -> {
                    Page<Role> page = invocation.getArgument(0);
                    page.setRecords(List.of(role));
                    page.setTotal(1);
                    return page;
                });
        Tenant tenant = new Tenant();
        tenant.setTenantId("000001");
        tenant.setTenantName("JYCloud 示例租户");
        when(tenantMapper.selectList(ArgumentMatchers.<Wrapper<Tenant>>any())).thenReturn(List.of(tenant));

        IPage<RoleVO> result = service.pageByCondition(new RoleQueryDTO());

        assertEquals("JYCloud 示例租户", result.getRecords().getFirst().getTenantName());
        verify(dataScopeRuleMapper, never()).selectList(any());
    }
}
