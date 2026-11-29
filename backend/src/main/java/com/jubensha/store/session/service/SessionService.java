package com.jubensha.store.session.service;

import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.group.entity.ScriptGroup;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.session.dto.AssignDmDTO;
import com.jubensha.store.session.dto.SessionCreateDTO;
import com.jubensha.store.session.dto.SessionQueryDTO;
import com.jubensha.store.session.entity.PlaySession;
import com.jubensha.store.session.entity.Room;
import com.jubensha.store.session.entity.TimeSlot;
import com.jubensha.store.session.vo.DmCandidateVO;
import com.jubensha.store.session.vo.SessionDetailVO;
import com.jubensha.store.session.vo.SessionVO;
import java.util.List;

/**
 * SessionService 服务接口。
 */
public interface SessionService {

    PageResult<SessionVO> page(SessionQueryDTO query);

    SessionDetailVO detail(Long id);

    PlaySession createFromGroup(ScriptGroup group, Script script);

    Long createWalkIn(SessionCreateDTO dto, Long operatorId);

    SessionVO assignDm(Long sessionId, AssignDmDTO dto, Long operatorId);

    List<DmCandidateVO> availableDms(Long sessionId);

    void checkin(Long sessionId);

    void finish(Long sessionId);

    void cancel(Long sessionId, String reason);

    PlaySession require(Long id);

    List<TimeSlot> enabledSlots();

    List<Room> enabledRooms();
}
