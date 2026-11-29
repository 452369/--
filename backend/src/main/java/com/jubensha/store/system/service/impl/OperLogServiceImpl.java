package com.jubensha.store.system.service.impl;

import com.jubensha.store.system.service.OperLogService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.log.OperLogPayload;
import com.jubensha.store.common.log.OperLogRecorder;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.system.dto.OperLogQueryDTO;
import com.jubensha.store.system.entity.SysOperLog;
import com.jubensha.store.system.mapper.SysOperLogMapper;
import com.jubensha.store.system.vo.OperLogVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

/**
 * 操作日志服务：实现 common 模块定义的 {@link OperLogRecorder} 契约并异步落库。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperLogServiceImpl implements OperLogService {

    private final SysOperLogMapper sysOperLogMapper;

    @Override
    @Async("storeAsyncExecutor")
    public void record(OperLogPayload payload) {
        try {
            SysOperLog log = new SysOperLog();
            log.setTraceId(payload.getTraceId());
            log.setUserId(payload.getUserId());
            log.setUsername(payload.getUsername());
            log.setModule(payload.getModule());
            log.setOperation(payload.getOperation());
            log.setMethod(payload.getMethod());
            log.setRequestUri(payload.getRequestUri());
            log.setHttpMethod(payload.getHttpMethod());
            log.setParams(payload.getParams());
            log.setResultCode(payload.getResultCode());
            log.setDurationMs(payload.getDurationMs());
            log.setSuccess(Boolean.TRUE.equals(payload.getSuccess()) ? 1 : 0);
            log.setErrorMsg(payload.getErrorMsg());
            log.setIp(payload.getIp());
            sysOperLogMapper.insert(log);
        } catch (Exception e) {
            log.warn("操作日志落库失败: {}", e.getMessage());
        }
    }

    public PageResult<OperLogVO> page(OperLogQueryDTO query) {
        LambdaQueryWrapper<SysOperLog> wrapper = Wrappers.<SysOperLog>lambdaQuery()
                .eq(query.getModule() != null && !query.getModule().isBlank(), SysOperLog::getModule, query.getModule())
                .like(query.getUsername() != null && !query.getUsername().isBlank(), SysOperLog::getUsername, query.getUsername())
                .eq(query.getSuccess() != null, SysOperLog::getSuccess, Boolean.TRUE.equals(query.getSuccess()) ? 1 : 0)
                .ge(query.getStartDate() != null, SysOperLog::getCreatedAt,
                        query.getStartDate() == null ? null : query.getStartDate().atStartOfDay())
                .le(query.getEndDate() != null, SysOperLog::getCreatedAt,
                        query.getEndDate() == null ? null : query.getEndDate().atTime(LocalTime.MAX));
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            String kw = query.getKeyword();
            wrapper.and(w -> w.like(SysOperLog::getOperation, kw)
                    .or().like(SysOperLog::getTraceId, kw)
                    .or().like(SysOperLog::getRequestUri, kw));
        }
        wrapper.orderByDesc(SysOperLog::getId);
        Page<SysOperLog> page = sysOperLogMapper.selectPage(query.toPage(SysOperLog.class), wrapper);
        return PageResult.of(page, this::toVo);
    }

    private OperLogVO toVo(SysOperLog entity) {
        OperLogVO vo = new OperLogVO();
        vo.setId(entity.getId());
        vo.setTraceId(entity.getTraceId());
        vo.setUserId(entity.getUserId());
        vo.setUsername(entity.getUsername());
        vo.setModule(entity.getModule());
        vo.setOperation(entity.getOperation());
        vo.setMethod(entity.getMethod());
        vo.setRequestUri(entity.getRequestUri());
        vo.setHttpMethod(entity.getHttpMethod());
        vo.setParams(entity.getParams());
        vo.setResultCode(entity.getResultCode());
        vo.setDurationMs(entity.getDurationMs());
        vo.setSuccess(entity.getSuccess() != null && entity.getSuccess() == 1);
        vo.setErrorMsg(entity.getErrorMsg());
        vo.setIp(entity.getIp());
        vo.setCreatedAt(entity.getCreatedAt());
        return vo;
    }
}
