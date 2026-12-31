package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.agent.entity.AgentVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Agent 版本 Mapper。
 */
@Mapper
public interface AgentVersionMapper extends BaseMapper<AgentVersion> {

    /**
     * 锁定当前租户的 Agent 版本，用于发布状态流转。
     *
     * @param id 版本ID
     * @return Agent版本
     */
    AgentVersion selectByIdForUpdate(@Param("id") Long id);

    /**
     * 查询 Agent 历史最大版本号，包含逻辑删除版本。
     *
     * @param agentId Agent定义ID
     * @return 最大版本号，无版本时返回0
     */
    int selectMaxVersionNo(@Param("agentId") Long agentId);

    /**
     * 删除 Agent 的草稿版本，已发布和历史版本不受影响。
     *
     * @param agentId Agent定义ID
     * @param deleteUid 删除人ID
     * @return 影响行数
     */
    int deleteDraftsByAgentId(
            @Param("agentId") Long agentId, @Param("deleteUid") Long deleteUid);
}
