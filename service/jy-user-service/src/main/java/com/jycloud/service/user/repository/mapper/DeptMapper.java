package com.jycloud.service.user.repository.mapper;

import com.jycloud.api.user.entity.Dept;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 部门表 Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-07-24
 */
@Mapper
public interface DeptMapper extends BaseMapper<Dept> {

    /**
     * 逻辑删除部门
     *
     * @param deptId    部门 ID
     * @param deleteUid 删除人 ID
     * @return 影响行数
     */
    int deleteById(@Param("deptId") Long deptId,
                   @Param("deleteUid") Long deleteUid);

    /**
     * 按版本号条件更新部门，并将版本号加一。
     *
     * @return 影响行数，0表示部门已被其他请求修改
     */
    int updateDeptWithVersion(@Param("deptId") Long deptId,
                              @Param("tenantId") String tenantId,
                              @Param("parentId") Long parentId,
                              @Param("deptName") String deptName,
                              @Param("sort") Integer sort,
                              @Param("remark") String remark,
                              @Param("status") Integer status,
                              @Param("version") Integer version,
                              @Param("updateUid") Long updateUid);
}
