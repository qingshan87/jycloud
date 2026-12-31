package com.jycloud.service.user.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.user.entity.DataScopeRule;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户或角色通用数据范围规则数据访问接口。
 */
@Mapper
public interface DataScopeRuleMapper extends BaseMapper<DataScopeRule> {
}
