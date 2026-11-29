package com.jubensha.store.system.service;

import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.system.enums.MessageType;
import com.jubensha.store.system.vo.MessageVO;
import java.util.List;

/**
 * MessageService 服务接口。
 */
public interface MessageService {

    void send(Long userId, MessageType type, String title, String content, Long bizId);

    void sendBatch(List<Long> userIds, MessageType type, String title, String content, Long bizId);

    PageResult<MessageVO> myMessages(Long userId, PageQuery query);

    long unreadCount(Long userId);

    void markRead(Long userId, Long messageId);

    void markAllRead(Long userId);
}
