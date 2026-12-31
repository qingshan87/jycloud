package com.jycloud.service.user.service.impl;

import com.jycloud.api.user.entity.Dept;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.service.user.repository.mapper.DeptMapper;
import com.jycloud.service.user.repository.mapper.UserMapper;
import com.jycloud.service.user.cache.DataScopeVersionCache;
import com.jycloud.service.user.service.DeptManagerService;
import com.jycloud.service.user.service.UserDeptService;
import com.jycloud.tool.common.exception.SysException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DeptServiceImplTest {

    @Mock
    private DeptMapper deptMapper;
    @Mock
    private UserDeptService userDeptService;
    @Mock
    private DeptManagerService deptManagerService;
    @Mock
    private UserMapper userMapper;
    @Mock
    private DataScopeVersionCache dataScopeVersionCache;

    private DeptServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DeptServiceImpl(
                userDeptService, deptManagerService, userMapper, dataScopeVersionCache);
        ReflectionTestUtils.setField(service, "baseMapper", deptMapper);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldRejectMovingDeptUnderItsDescendant() {
        Dept root = dept(1L, 0L, "总部", 1);
        Dept child = dept(2L, 1L, "财务部", 1);
        Dept grandchild = dept(3L, 2L, "核算组", 1);
        when(deptMapper.selectById(1L)).thenReturn(root);
        when(deptMapper.selectById(3L)).thenReturn(grandchild);
        when(deptMapper.selectById(2L)).thenReturn(child);

        Dept update = dept(1L, 3L, "总部", 1);
        update.setVersion(0);

        assertThrows(SysException.class, () -> service.updateDept(update));
    }

    @Test
    void shouldRejectStaleVersion() {
        Dept current = dept(1L, 0L, "总部", 1);
        when(deptMapper.selectById(1L)).thenReturn(current);
        when(deptMapper.selectCount(any())).thenReturn(0L);
        when(deptMapper.updateDeptWithVersion(1L, "000001", 0L, "新名称",
                0, null, 1, 0, null)).thenReturn(0);

        Dept update = dept(1L, 0L, "新名称", 1);
        update.setVersion(0);

        assertThrows(SysException.class, () -> service.updateDept(update));
    }

    @Test
    void shouldInitializeDeptVersionOnCreate() {
        LoginVal login = new LoginVal();
        login.setTenantId("000001");
        login.setUserId("9");
        UserContext.set(login);
        Dept dept = dept(null, 0L, "采购部", null);
        dept.setVersion(null);
        when(deptMapper.selectCount(any())).thenReturn(0L);
        when(deptMapper.insert(any(Dept.class))).thenReturn(1);

        service.createDept(dept);

        org.junit.jupiter.api.Assertions.assertEquals(0, dept.getVersion());
        org.junit.jupiter.api.Assertions.assertEquals(1, dept.getStatus());
        verify(deptMapper).insert(dept);
    }

    private static Dept dept(Long id, Long parentId, String name, Integer status) {
        Dept dept = new Dept();
        dept.setDeptId(id);
        dept.setParentId(parentId);
        dept.setDeptName(name);
        dept.setSort(0);
        dept.setStatus(status);
        dept.setVersion(0);
        dept.setTenantId("000001");
        return dept;
    }
}
