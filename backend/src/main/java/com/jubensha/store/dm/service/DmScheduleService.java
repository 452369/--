package com.jubensha.store.dm.service;

import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.dm.dto.ScheduleCreateDTO;
import com.jubensha.store.dm.dto.ScheduleQueryDTO;
import com.jubensha.store.dm.entity.DmProfile;
import com.jubensha.store.dm.entity.DmSchedule;
import com.jubensha.store.dm.vo.DmPerformanceVO;
import com.jubensha.store.dm.vo.ScheduleVO;
import com.jubensha.store.session.entity.PlaySession;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DmScheduleService 服务接口。
 */
public interface DmScheduleService {

    PageResult<ScheduleVO> page(ScheduleQueryDTO query);

    List<ScheduleVO> range(Long dmId, LocalDate startDate, LocalDate endDate);

    ScheduleVO create(ScheduleCreateDTO dto, Long operatorId);

    DmSchedule occupy(DmProfile dm, PlaySession session, String source, Long operatorId);

    void delete(Long scheduleId);

    void releaseBySession(Long sessionId);

    DmSchedule findConflict(Long dmId, LocalDateTime start, LocalDateTime end, Long excludeScheduleId, int rest);

    String conflictReason(Long dmId, LocalDateTime start, LocalDateTime end);

    List<DmPerformanceVO> performance(LocalDateTime from, LocalDateTime to);

    DmProfile requireDm(Long dmId);
}
