package com.jycloud.service.agent.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import com.jycloud.api.agent.entity.AgentToolCall;
import com.jycloud.api.agent.vo.AgentToolAuditMetricVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Agent 工具调用与人工确认记录 Mapper。
 */
@Mapper
public interface AgentToolCallMapper extends BaseMapper<AgentToolCall> {

    /**
     * 按工具聚合调用次数、异常次数和平均耗时。
     *
     * <p>通过 run_id 关联 Run，并复用运行审计时间、状态和身份过滤条件。</p>
     */
    List<AgentToolAuditMetricVO> selectAuditToolMetrics(
            @Param("query") AgentRunAuditQueryDTO query);
}
