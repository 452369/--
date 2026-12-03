package com.jubensha.store.system.service.impl;

import com.jubensha.store.system.service.MessageService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.result.PageQuery;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.system.entity.SysMessage;
import com.jubensha.store.system.enums.MessageType;
import com.jubensha.store.system.mapper.SysMessageMapper;
import com.jubensha.store.system.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 站内消息服务：拼局成团、订单支付、开场提醒等节点触达用户。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final SysMessageMapper sysMessageMapper;

    /** 异步发送站内消息，失败不影响主流程 */
    @Async("storeAsyncExecutor")
    public void send(Long userId, MessageType type, String title, String content, Long bizId) {
        if (userId == null) {
            return;
        }
        try {
            SysMessage message = new SysMessage();
            message.setUserId(userId);
            message.setMsgType(type);
            message.setTitle(title);
            message.setContent(content);
            message.setBizId(bizId);
            message.setReadFlag(0);
            sysMessageMapper.insert(message);
        } catch (Exception e) {
            log.warn("站内消息发送失败 userId={} err={}", userId, e.getMessage());
        }
    }

    public void sendBatch(List<Long> userIds, MessageType type, String title, String content, Long bizId) {
        if (userIds == null) {
            return;
        }
        userIds.forEach(id -> send(id, type, title, content, bizId));
    }

    public PageResult<MessageVO> myMessages(Long userId, PageQuery query) {
        // 默认「未读优先 + 最新在前」由 wrapper 控制；分页默认 id desc 会顶掉 readFlag asc
        Page<SysMessage> page = (query.getSortBy() == null || query.getSortBy().isBlank())
                ? new Page<>(query.currentPage(), query.pageSize())
                : query.toPage(SysMessage.class, "id");
        page = sysMessageMapper.selectPage(page, Wrappers.<SysMessage>lambdaQuery()
                .eq(SysMessage::getUserId, userId)
                .orderByAsc(SysMessage::getReadFlag)
                .orderByDesc(SysMessage::getId));
        return PageResult.of(page, this::toVo);
    }

    public long unreadCount(Long userId) {
        return sysMessageMapper.selectCount(Wrappers.<SysMessage>lambdaQuery()
                .eq(SysMessage::getUserId, userId)
                .eq(SysMessage::getReadFlag, 0));
    }

    public void markRead(Long userId, Long messageId) {
        SysMessage message = sysMessageMapper.selectById(messageId);
        if (message == null || !userId.equals(message.getUserId())) {
            return;
        }
        message.setReadFlag(1);
        sysMessageMapper.updateById(message);
    }

    public void markAllRead(Long userId) {
        SysMessage update = new SysMessage();
        update.setReadFlag(1);
        sysMessageMapper.update(update, Wrappers.<SysMessage>lambdaUpdate()
                .eq(SysMessage::getUserId, userId)
                .eq(SysMessage::getReadFlag, 0));
    }

    private MessageVO toVo(SysMessage entity) {
        MessageVO vo = new MessageVO();
        vo.setId(entity.getId());
        vo.setMsgType(entity.getMsgType() == null ? null : entity.getMsgType().getCode());
        vo.setMsgTypeLabel(entity.getMsgType() == null ? null : entity.getMsgType().getLabel());
        vo.setTitle(entity.getTitle());
        vo.setContent(entity.getContent());
        vo.setBizId(entity.getBizId());
        vo.setReadFlag(entity.getReadFlag());
        vo.setCreatedAt(entity.getCreatedAt());
        return vo;
    }
}
