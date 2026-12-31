package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.agent.entity.AgentProject;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户个人项目 Mapper。
 */
@Mapper
public interface AgentProjectMapper extends BaseMapper<AgentProject> {
}
