package com.jycloud.service.user.repository.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.user.entity.UserTenant;
import com.jycloud.api.user.vo.UserTenantVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 用户租户表 Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-07-24
 */
@Mapper
public interface UserTenantMapper extends BaseMapper<UserTenant> {

    /**
     * 查询用户关联的租户列表
     */
    List<UserTenantVO> selectUserTenantVOList(@Param("userId") Long userId);

    /**
     * 忽略租户过滤查询多个用户的全部租户关系，用于全局删除保护校验。
     *
     * @param userIds 用户 ID 集合
     * @return 这些用户在所有租户中的关联关系
     */
    @InterceptorIgnore(tenantLine = "true")
    List<UserTenant> selectAllByUserIds(@Param("userIds") List<Long> userIds);
}
