package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.agent.entity.AgentDefinition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Agent 定义 Mapper。
 */
@Mapper
public interface AgentDefinitionMapper extends BaseMapper<AgentDefinition> {

    /**
     * 锁定当前租户的 Agent 定义，用于版本号分配和发布状态流转。
     *
     * @param id Agent定义ID
     * @return Agent定义
     */
    AgentDefinition selectByIdForUpdate(@Param("id") Long id);

    /**
     * 逻辑删除 Agent 定义。
     *
     * @param id Agent定义ID
     * @param deleteUid 删除人ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id, @Param("deleteUid") Long deleteUid);
}
