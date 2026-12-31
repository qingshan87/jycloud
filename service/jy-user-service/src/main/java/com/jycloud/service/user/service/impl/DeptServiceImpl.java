package com.jycloud.service.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.user.entity.Dept;
import com.jycloud.api.user.entity.DeptManager;
import com.jycloud.api.user.entity.User;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.vo.DeptVO;
import com.jycloud.service.user.repository.mapper.DeptMapper;
import com.jycloud.service.user.repository.mapper.UserMapper;
import com.jycloud.service.user.cache.DataScopeVersionCache;
import com.jycloud.service.user.service.DeptManagerService;
import com.jycloud.service.user.service.DeptService;
import com.jycloud.service.user.service.UserDeptService;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import com.jycloud.tool.common.util.DtoEntityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 部门树与部门主数据服务实现。
 *
 * <p>部门移动时执行循环关系校验，更新时使用版本号乐观锁，并限制停用和删除仍被使用的部门。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeptServiceImpl extends ServiceImpl<DeptMapper, Dept> implements DeptService {

    private static final long TOP_PARENT_ID = 0L;

    private final UserDeptService userDeptService;
    private final DeptManagerService deptManagerService;
    private final UserMapper userMapper;
    private final DataScopeVersionCache dataScopeVersionCache;

    @Override
    public List<DeptVO> listDeptTree(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            return new ArrayList<>();
        }
        List<Dept> depts = this.list(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId)
                .orderByAsc(Dept::getSort));
        if (CollectionUtils.isEmpty(depts)) {
            return new ArrayList<>();
        }

        List<Long> deptIds = depts.stream().map(Dept::getDeptId).filter(Objects::nonNull).toList();
        Map<Long, List<DeptManager>> managerMap = deptManagerService
                .listActiveManagersBatch(deptIds, tenantId)
                .stream()
                .collect(Collectors.groupingBy(DeptManager::getDeptId));
        Set<Long> managerUserIds = managerMap.values().stream()
                .flatMap(List::stream)
                .map(DeptManager::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> managerUserMap = managerUserIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(managerUserIds).stream()
                .collect(Collectors.toMap(User::getUserId, Function.identity(), (left, right) -> left));
        Map<Long, Long> memberCountMap = userDeptService.list(new LambdaQueryWrapper<UserDept>()
                        .eq(UserDept::getTenantId, tenantId)
                        .in(UserDept::getDeptId, deptIds))
                .stream()
                .collect(Collectors.groupingBy(UserDept::getDeptId, Collectors.counting()));

        Map<Long, List<DeptVO>> group = depts.stream()
                .map(dept -> toDeptVO(dept, managerMap, managerUserMap, memberCountMap))
                .collect(Collectors.groupingBy(
                        vo -> vo.getParentId() == null ? TOP_PARENT_ID : vo.getParentId(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<DeptVO> roots = group.getOrDefault(TOP_PARENT_ID, new ArrayList<>());
        roots.forEach(root -> buildChildren(root, group));
        return roots;
    }

    private DeptVO toDeptVO(Dept dept, Map<Long, List<DeptManager>> managerMap,
                            Map<Long, User> userMap, Map<Long, Long> memberCountMap) {
        DeptVO vo = DtoEntityUtil.trans(dept, DeptVO.class);
        List<DeptManager> managers = managerMap.getOrDefault(dept.getDeptId(), List.of());
        vo.setPrimaryManagerName(findManagerName(managers, "PRIMARY", userMap));
        vo.setActingManagerName(findManagerName(managers, "ACTING", userMap));
        vo.setMemberCount(memberCountMap.getOrDefault(dept.getDeptId(), 0L).intValue());
        return vo;
    }

    private String findManagerName(List<DeptManager> managers, String type, Map<Long, User> userMap) {
        return managers.stream()
                .filter(manager -> type.equals(manager.getManagerType()))
                .map(manager -> userMap.get(manager.getUserId()))
                .filter(Objects::nonNull)
                .map(user -> StringUtils.defaultIfBlank(
                        user.getRealname(),
                        StringUtils.defaultIfBlank(user.getUsername(), String.valueOf(user.getUserId()))))
                .findFirst()
                .orElse(null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Dept createDept(Dept dept) {
        if (dept == null || StringUtils.isBlank(dept.getDeptName())) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT);
        }

        String tenantId = UserContext.getTenantId();
        if (StringUtils.isBlank(tenantId)) {
            throw new SysException("租户ID不能为空");
        }

        fillDefault(dept);
        validateParent(dept.getParentId(), null);
        // 应用层先校验同名，数据库唯一索引负责并发兜底。
        if (checkDeptName(tenantId, dept.getParentId(), dept.getDeptName())) {
            throw new SysException("同级下已存在同名部门");
        }

        dept.setTenantId(tenantId);
        this.save(dept);
        return dept;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Dept updateDept(Dept dept) {
        if (dept == null || dept.getDeptId() == null || dept.getParentId() == null
                || StringUtils.isBlank(dept.getDeptName()) || dept.getVersion() == null) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT);
        }

        Dept oldDept = getDeptOrThrow(dept.getDeptId());
        validateParent(dept.getParentId(), dept.getDeptId());
        if (checkDeptName(oldDept.getTenantId(), dept.getParentId(), dept.getDeptName(), dept.getDeptId())) {
            throw new SysException("同级下已存在同名部门");
        }
        // 未传字段保持原值；名称和上级关系必须由编辑表单完整提交。
        Integer status = dept.getStatus() == null ? oldDept.getStatus() : dept.getStatus();
        Integer sort = dept.getSort() == null ? oldDept.getSort() : dept.getSort();
        if (Integer.valueOf(0).equals(status) && Integer.valueOf(1).equals(oldDept.getStatus())) {
            ensureCanDisable(dept.getDeptId());
        }
        int affected = this.baseMapper.updateDeptWithVersion(
                dept.getDeptId(),
                oldDept.getTenantId(),
                dept.getParentId(),
                dept.getDeptName(),
                sort,
                dept.getRemark(),
                status,
                dept.getVersion(),
                currentUserId());
        if (affected == 0) {
            throw new SysException("部门已被其他请求修改，请刷新后重试");
        }
        dataScopeVersionCache.incr(oldDept.getTenantId());
        return this.getById(dept.getDeptId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDept(Long deptId) {
        if (deptId == null) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT);
        }
        Dept dept = getDeptOrThrow(deptId);

        long childCount = this.count(new LambdaQueryWrapper<Dept>().eq(Dept::getParentId, deptId));
        if (childCount > 0) {
            throw new SysException("存在子部门，请先删除子部门");
        }

        if (userDeptService.existsByDeptId(deptId)) {
            throw new SysException("该部门已绑定用户，请先解除关联");
        }
        if (deptManagerService.existsManagerRelationByDeptId(deptId)) {
            throw new SysException("该部门存在负责人关系，不能删除，请改为停用");
        }

        this.baseMapper.deleteById(deptId, currentUserId());
        dataScopeVersionCache.incr(dept.getTenantId());

        log.info("部门已删除: deptId={}, tenantId={}", deptId, dept.getTenantId());
    }

    @Override
    public Dept getDeptById(Long deptId) {
        if (deptId == null) {
            return null;
        }
        return this.getById(deptId);
    }

    @Override
    public Set<Long> listDeptAndDescendantIds(Long deptId, String tenantId) {
        return listDeptAndDescendantIdsBatch(List.of(deptId), tenantId)
                .getOrDefault(deptId, Set.of());
    }

    @Override
    public Map<Long, Set<Long>> listDeptAndDescendantIdsBatch(
            Collection<Long> deptIds, String tenantId) {
        if (CollectionUtils.isEmpty(deptIds) || StringUtils.isBlank(tenantId)) {
            return Map.of();
        }
        List<Dept> depts = this.list(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId));
        Map<Long, List<Long>> children = depts.stream()
                .collect(Collectors.groupingBy(
                        dept -> dept.getParentId() == null ? TOP_PARENT_ID : dept.getParentId(),
                        Collectors.mapping(Dept::getDeptId, Collectors.toList())));
        Map<Long, Set<Long>> resultMap = new LinkedHashMap<>();
        for (Long deptId : deptIds.stream().filter(Objects::nonNull).distinct().toList()) {
            if (depts.stream().noneMatch(dept -> deptId.equals(dept.getDeptId()))) {
                continue;
            }
            Set<Long> result = new HashSet<>();
            Deque<Long> queue = new ArrayDeque<>();
            queue.add(deptId);
            while (!queue.isEmpty()) {
                Long current = queue.removeFirst();
                if (result.add(current)) {
                    queue.addAll(children.getOrDefault(current, List.of()));
                }
            }
            resultMap.put(deptId, result);
        }
        return resultMap;
    }

    /**
     * 填充新增部门的默认值并禁止外部指定主键。
     */
    private void fillDefault(Dept dept) {
        dept.setDeptId(null);
        if (dept.getParentId() == null) {
            dept.setParentId(TOP_PARENT_ID);
        }
        if (dept.getSort() == null) {
            dept.setSort(0);
        }
        if (dept.getStatus() == null) {
            dept.setStatus(1);
        }
        if (dept.getVersion() == null) {
            dept.setVersion(0);
        }
    }

    /**
     * 校验上级部门归属、启停状态和树关系。
     *
     * @param parentId 上级部门 ID
     * @param deptId   当前部门 ID（新增为 null）
     */
    private void validateParent(Long parentId, Long deptId) {
        long parent = parentId == null ? TOP_PARENT_ID : parentId;
        if (parent == TOP_PARENT_ID) {
            return;
        }
        Dept parentDept = this.getById(parent);
        if (parentDept == null) {
            throw new SysException("上级部门不存在");
        }
        if (!Integer.valueOf(1).equals(parentDept.getStatus())) {
            throw new SysException("上级部门已停用");
        }
        if (deptId != null && wouldCreateCycle(deptId, parent, parentDept.getTenantId())) {
            throw new SysException("上级部门不能是自身或当前部门的下级部门");
        }
    }

    /**
     * 沿候选上级部门向上检查，阻止把部门移动到自身或任意下级部门。
     */
    private boolean wouldCreateCycle(Long deptId, Long candidateParentId, String tenantId) {
        Long current = candidateParentId;
        Set<Long> visited = new HashSet<>();
        while (current != null && current != TOP_PARENT_ID) {
            if (deptId.equals(current)) {
                return true;
            }
            if (!visited.add(current)) {
                throw new SysException("现有部门树存在循环关系，请先修复数据");
            }
            Dept dept = this.getById(current);
            if (dept == null || !StringUtils.equals(tenantId, dept.getTenantId())) {
                throw new SysException("上级部门不存在");
            }
            current = dept.getParentId();
        }
        return false;
    }

    /**
     * 校验部门是否满足停用条件：不能有启用中的下级部门或绑定用户。
     */
    private void ensureCanDisable(Long deptId) {
        long childCount = this.count(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getParentId, deptId)
                .eq(Dept::getStatus, 1));
        if (childCount > 0) {
            throw new SysException("存在启用中的下级部门，不能停用");
        }
        if (userDeptService.existsByDeptId(deptId)) {
            throw new SysException("部门仍绑定用户，请先调整用户部门");
        }
    }

    /**
     * 返回当前上下文中的操作人，供版本更新审计使用。
     */
    private Long currentUserId() {
        String userId = UserContext.getUserId();
        return StringUtils.isNotBlank(userId) ? Long.valueOf(userId) : null;
    }

    /**
     * 校验同级部门名是否已存在
     */
    private boolean checkDeptName(String tenantId, Long parentId, String deptName) {
        return checkDeptName(tenantId, parentId, deptName, null);
    }

    /**
     * 校验同级部门名是否已存在（排除自身，用于更新）
     */
    private boolean checkDeptName(String tenantId, Long parentId, String deptName, Long deptId) {
        LambdaQueryWrapper<Dept> qw = new LambdaQueryWrapper<>();
        qw.eq(Dept::getTenantId, tenantId)
                .eq(Dept::getParentId, parentId)
                .eq(Dept::getDeptName, deptName);
        if (deptId != null) {
            qw.ne(Dept::getDeptId, deptId);
        }
        return this.count(qw) > 0;
    }

    /**
     * 查询部门，不存在时抛出业务异常。
     */
    private Dept getDeptOrThrow(Long deptId) {
        Dept dept = this.getById(deptId);
        if (dept == null) {
            throw new SysException(ResponseCode.CHECK_NO_DATA);
        }
        return dept;
    }

    /**
     * 按 parentId 分组递归组装部门树。
     */
    private void buildChildren(DeptVO parent, Map<Long, List<DeptVO>> group) {
        List<DeptVO> children = group.get(parent.getDeptId());
        if (CollectionUtils.isEmpty(children)) {
            return;
        }
        parent.setChildren(children);
        children.forEach(child -> buildChildren(child, group));
    }
}

