package com.jycloud.service.user.service.impl;

import com.jycloud.api.user.entity.DataScopeRule;
import com.jycloud.api.user.entity.Role;
import com.jycloud.api.user.entity.User;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jycloud.service.user.repository.mapper.DataScopeRuleMapper;
import com.jycloud.service.user.repository.mapper.RoleMapper;
import com.jycloud.service.user.repository.mapper.UserMapper;
import com.jycloud.service.user.cache.DataScopeVersionCache;
import com.jycloud.service.user.cache.UserDataScopeCache;
import com.jycloud.service.user.service.DeptService;
import com.jycloud.service.user.service.UserAuthorityService;
import com.jycloud.service.user.service.UserDeptService;
import com.jycloud.service.user.service.UserTenantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.apache.ibatis.builder.MapperBuilderAssistant;

import java.util.Set;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class DataScopeRuleServiceImplTest {

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                DataScopeRule.class);
    }

    @Mock
    private DataScopeRuleMapper dataScopeRuleMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private RoleMapper roleMapper;
    @Mock
    private UserTenantService userTenantService;
    @Mock
    private UserDeptService userDeptService;
    @Mock
    private DeptService deptService;
    @Mock
    private UserAuthorityService userAuthorityService;
    @Mock
    private DataScopeVersionCache dataScopeVersionCache;
    @Mock
    private UserDataScopeCache userDataScopeCache;

    private DataScopeRuleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DataScopeRuleServiceImpl(
                userMapper, roleMapper, userTenantService,
                userDeptService, deptService, userAuthorityService,
                dataScopeVersionCache, userDataScopeCache);
        ReflectionTestUtils.setField(service, "baseMapper", dataScopeRuleMapper);
        lenient().when(dataScopeVersionCache.getVersion("000001")).thenReturn(1L);
        User user = new User();
        user.setUserId(10L);
        user.setStatus(1);
        lenient().when(userMapper.selectById(10L)).thenReturn(user);
    }

    @Test
    void shouldResolveDirectDeptAndChildRule() {
        DataScopeRule rule = new DataScopeRule();
        rule.setId(1L);
        rule.setSubjectType("USER");
        rule.setSubjectId(10L);
        rule.setScopeType("DEPT_AND_CHILD");
        rule.setStatus(1);
        rule.setVersion(2);
        rule.setTenantId("000001");
        when(userTenantService.exists(any())).thenReturn(true);
        when(dataScopeRuleMapper.selectOne(any(), anyBoolean())).thenReturn(rule);
        UserDept userDept = new UserDept();
        userDept.setDeptId(20L);
        when(userDeptService.getUserDept(10L, "000001")).thenReturn(userDept);
        when(deptService.listDeptAndDescendantIds(20L, "000001")).thenReturn(Set.of(20L, 21L));

        EffectiveDataScopeVO result = service.resolveEffective("000001", 10L);

        assertEquals(20L, result.getDeptId());
        assertEquals(Set.of(20L, 21L), result.getDeptIds());
        assertEquals("DEPT_AND_CHILD", result.getScopeType());
        assertEquals(1L, result.getScopeVersion());
        assertFalse(result.isAllTenant());
    }

    @Test
    void shouldFailClosedWhenThereIsNoRule() {
        when(userTenantService.exists(any())).thenReturn(true);
        when(dataScopeRuleMapper.selectOne(any(), anyBoolean())).thenReturn(null);
        when(userAuthorityService.listDataIds(10L, "000001", 0)).thenReturn(Set.of());

        EffectiveDataScopeVO result = service.resolveEffective("000001", 10L);

        assertEquals(null, result.getScopeType());
        assertTrue(result.getDeptIds().isEmpty());
        assertFalse(result.isAllTenant());
    }

    @Test
    void shouldUseHighestScopeAcrossRoles() {
        when(userTenantService.exists(any())).thenReturn(true);
        when(dataScopeRuleMapper.selectOne(any(), anyBoolean())).thenReturn(null);
        when(userAuthorityService.listDataIds(10L, "000001", 0)).thenReturn(Set.of(11L, 12L));
        Role role11 = new Role();
        role11.setRoleId(11L);
        role11.setTenantId("000001");
        role11.setStatus(1);
        Role role12 = new Role();
        role12.setRoleId(12L);
        role12.setTenantId("000001");
        role12.setStatus(1);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role11, role12));
        DataScopeRule self = new DataScopeRule();
        self.setId(1L);
        self.setScopeType("SELF");
        self.setStatus(1);
        self.setVersion(0);
        DataScopeRule dept = new DataScopeRule();
        dept.setId(2L);
        dept.setScopeType("DEPT");
        dept.setStatus(1);
        dept.setVersion(0);
        when(dataScopeRuleMapper.selectList(any())).thenReturn(List.of(self, dept));
        UserDept userDept = new UserDept();
        userDept.setDeptId(20L);
        when(userDeptService.getUserDept(10L, "000001")).thenReturn(userDept);

        EffectiveDataScopeVO result = service.resolveEffective("000001", 10L);

        assertEquals("DEPT", result.getScopeType());
        assertEquals(Set.of(20L), result.getDeptIds());
    }
}
