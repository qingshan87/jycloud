package com.jycloud.service.agent.repository.mapper;

import com.jycloud.api.agent.entity.AgentMessage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * Agent会话最终消息 Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-11-10
 */
@Mapper
public interface AgentMessageMapper extends BaseMapper<AgentMessage> {

}
