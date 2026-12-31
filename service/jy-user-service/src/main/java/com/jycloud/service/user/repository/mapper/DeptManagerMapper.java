package com.jycloud.service.user.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.user.entity.DeptManager;
import org.apache.ibatis.annotations.Mapper;

/**
 * 部门负责人关系数据访问接口。
 */
@Mapper
public interface DeptManagerMapper extends BaseMapper<DeptManager> {
}
