package com.jubensha.store.group.service;

import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.group.dto.GroupCreateDTO;
import com.jubensha.store.group.dto.GroupQueryDTO;
import com.jubensha.store.group.entity.ScriptGroup;
import com.jubensha.store.group.vo.GroupDetailVO;
import com.jubensha.store.group.vo.GroupVO;
import com.jubensha.store.group.vo.SlotVO;
import com.jubensha.store.order.event.OrderCancelledEvent;
import com.jubensha.store.order.event.OrderPaidEvent;
import java.time.LocalDate;
import java.util.List;

/**
 * GroupService 服务接口。
 */
public interface GroupService {

    GroupDetailVO create(GroupCreateDTO dto, Long userId);

    PageResult<GroupVO> page(GroupQueryDTO query, Long userId);

    GroupDetailVO detail(Long id, Long userId);

    GroupDetailVO join(Long groupId, Long userId);

    void quit(Long groupId, Long userId);

    void formGroup(ScriptGroup group, Long operatorId);

    GroupDetailVO lock(Long groupId, Long operatorId);

    GroupDetailVO convertFullCar(Long groupId, Long operatorId);

    void cancel(Long groupId, String reason, Long operatorId, boolean admin);

    int dissolveExpiredGroups();

    List<SlotVO> slots(Long scriptId, LocalDate date);

    void onOrderPaid(OrderPaidEvent event);

    void onOrderCancelled(OrderCancelledEvent event);

    ScriptGroup require(Long id);
}
