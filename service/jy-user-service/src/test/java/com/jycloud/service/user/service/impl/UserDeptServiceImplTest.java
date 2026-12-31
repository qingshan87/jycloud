package com.jycloud.service.user.service.impl;

import com.jycloud.api.user.entity.Dept;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.service.user.repository.mapper.DeptMapper;
import com.jycloud.service.user.repository.mapper.UserDeptMapper;
import com.jycloud.service.user.repository.mapper.UserMapper;
import com.jycloud.service.user.cache.DataScopeVersionCache;
import com.jycloud.service.user.service.UserTenantService;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserDeptServiceImplTest {

    @Mock
    private UserDeptMapper userDeptMapper;
    @Mock
    private DeptMapper deptMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private UserTenantService userTenantService;
    @Mock
    private DataScopeVersionCache dataScopeVersionCache;

    private UserDeptServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserDeptServiceImpl(
                deptMapper, userMapper, userTenantService, dataScopeVersionCache);
        ReflectionTestUtils.setField(service, "baseMapper", userDeptMapper);
        LoginVal login = new LoginVal();
        login.setTenantId("000001");
        login.setUserId("9");
        UserContext.set(login);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldRejectInactiveDepartment() {
        when(userTenantService.exists(any())).thenReturn(true);
        when(userDeptMapper.selectOne(any(), anyBoolean())).thenReturn(null);
        Dept dept = new Dept();
        dept.setDeptId(10L);
        dept.setTenantId("000001");
        dept.setStatus(0);
        when(deptMapper.selectById(10L)).thenReturn(dept);

        assertThrows(SysException.class, () -> service.setUserDept(1L, 10L));
        verify(userDeptMapper, never()).insert(any(UserDept.class));
    }

    @Test
    void shouldUpdateExistingPrimaryDepartmentWithoutDeleteInsert() {
        when(userTenantService.exists(any())).thenReturn(true);
        UserDept existing = new UserDept();
        existing.setId(100L);
        existing.setUserId(1L);
        existing.setTenantId("000001");
        existing.setDeptId(10L);
        when(userDeptMapper.selectOne(any(), anyBoolean())).thenReturn(existing);
        Dept dept = new Dept();
        dept.setDeptId(20L);
        dept.setTenantId("000001");
        dept.setStatus(1);
        when(deptMapper.selectById(20L)).thenReturn(dept);
        when(userDeptMapper.updateById(any(UserDept.class))).thenReturn(1);

        service.setUserDept(1L, 20L);

        verify(userDeptMapper).updateById(existing);
        verify(userDeptMapper, never()).delete(any());
        verify(userDeptMapper, never()).insert(any(UserDept.class));
    }
}
