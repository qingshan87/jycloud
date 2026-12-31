package com.jycloud.service.agent.repository.mapper;

import com.jycloud.api.agent.entity.AgentAccessGrant;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * Agent指定授权 Mapper 接口
 * </p>
 *
 * @author jycloud
 * @since 2026-11-09
 */
@Mapper
public interface AgentAccessGrantMapper extends BaseMapper<AgentAccessGrant> {

}
