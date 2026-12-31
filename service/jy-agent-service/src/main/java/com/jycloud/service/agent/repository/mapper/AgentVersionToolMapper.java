package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.agent.entity.AgentVersionTool;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * Agent 版本工具绑定 Mapper。
 */
@Mapper
public interface AgentVersionToolMapper extends BaseMapper<AgentVersionTool> {

    /**
     * 逻辑删除指定版本的现有工具绑定。
     *
     * @param versionId Agent版本ID
     * @param deleteUid 删除人ID
     * @return 影响行数
     */
    int deleteByVersionId(
            @Param("versionId") Long versionId,
            @Param("deleteUid") Long deleteUid);

    /**
     * 删除 Agent 所有草稿版本的工具绑定。
     *
     * @param agentId Agent定义ID
     * @param deleteUid 删除人ID
     * @return 影响行数
     */
    int deleteByAgentDraftVersions(
            @Param("agentId") Long agentId,
            @Param("deleteUid") Long deleteUid);
}
