package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.vo.AgentModelConfigAffectedAgentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 模型接入配置 Mapper。
 */
@Mapper
public interface AgentModelConfigMapper extends BaseMapper<AgentModelConfig> {

    /**
     * 统计引用当前模型接入配置的有效 Agent 版本数量。
     *
     * @param id 配置 ID
     * @return 引用数量
     */
    long countAgentVersionReferences(@Param("id") Long id);

    /**
     * 查询引用指定模型接入配置的 Agent 版本。
     *
     * @param id 配置 ID
     * @return 受影响 Agent 版本清单
     */
    List<AgentModelConfigAffectedAgentVO> selectAffectedAgents(@Param("id") Long id);

    /**
     * 逻辑删除模型接入配置。
     *
     * @param id 配置 ID
     * @param deleteUid 删除人 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id, @Param("deleteUid") Long deleteUid);
}
