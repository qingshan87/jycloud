package com.jycloud.service.mcp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.mcp.dto.McpCallLogQueryDTO;
import com.jycloud.api.mcp.entity.McpCallLog;
import com.jycloud.service.mcp.repository.mapper.McpCallLogMapper;
import com.jycloud.service.mcp.service.McpCallLogService;
import com.jycloud.tool.common.util.DtoEntityUtil;
import com.jycloud.tool.mp.utils.SortUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * MCP 调用审计服务实现类
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class McpCallLogServiceImpl extends ServiceImpl<McpCallLogMapper, McpCallLog>
        implements McpCallLogService {

    @Override
    @Async
    public void record(McpCallLog callLog) {
        if (callLog == null) {
            return;
        }
        try {
            if (callLog.getCreateTime() == null) {
                callLog.setCreateTime(LocalDateTime.now());
            }
            this.save(callLog);
        } catch (Exception e) {
            log.error("【MCP审计】保存调用日志失败, requestId={}, toolCode={}",
                    callLog.getRequestId(), callLog.getToolCode(), e);
        }
    }

    @Override
    public IPage<McpCallLog> pageByCondition(McpCallLogQueryDTO query) {
        McpCallLogQueryDTO safeQuery = query == null ? new McpCallLogQueryDTO() : query;
        McpCallLog entity = DtoEntityUtil.trans(safeQuery, McpCallLog.class);
        LambdaQueryWrapper<McpCallLog> wrapper = new LambdaQueryWrapper<>(entity)
                .ge(safeQuery.getStartTime() != null, McpCallLog::getCreateTime, safeQuery.getStartTime())
                .le(safeQuery.getEndTime() != null, McpCallLog::getCreateTime, safeQuery.getEndTime());

        Page<McpCallLog> page = new Page<>();
        SortUtil.handlePageSortMulti(safeQuery, page, "id", SortUtil.ORDER_DESC, false);
        return this.baseMapper.selectPage(page, wrapper);
    }
}
