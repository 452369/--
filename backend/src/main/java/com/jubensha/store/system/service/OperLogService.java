package com.jubensha.store.system.service;

import com.jubensha.store.common.log.OperLogPayload;
import com.jubensha.store.common.log.OperLogRecorder;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.system.dto.OperLogQueryDTO;
import com.jubensha.store.system.vo.OperLogVO;

/**
 * OperLogService 服务接口。
 */
public interface OperLogService extends OperLogRecorder {

    void record(OperLogPayload payload);

    PageResult<OperLogVO> page(OperLogQueryDTO query);
}
