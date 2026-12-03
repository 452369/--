package com.jubensha.store.community.service.impl;

import com.jubensha.store.community.service.CarpoolService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.common.util.IdGenerator;
import com.jubensha.store.community.dto.CarpoolQueryDTO;
import com.jubensha.store.community.dto.CarpoolReplyDTO;
import com.jubensha.store.community.dto.CarpoolSaveDTO;
import com.jubensha.store.community.entity.CarpoolPost;
import com.jubensha.store.community.entity.CarpoolReply;
import com.jubensha.store.community.enums.CarpoolStatus;
import com.jubensha.store.community.mapper.CarpoolPostMapper;
import com.jubensha.store.community.mapper.CarpoolReplyMapper;
import com.jubensha.store.community.vo.CarpoolPostVO;
import com.jubensha.store.community.vo.CarpoolReplyVO;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.session.entity.TimeSlot;
import com.jubensha.store.session.mapper.TimeSlotMapper;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 拼车广场服务。
 */
@Service
@RequiredArgsConstructor
public class CarpoolServiceImpl implements CarpoolService {

    private final CarpoolPostMapper carpoolPostMapper;
    private final CarpoolReplyMapper carpoolReplyMapper;
    private final ScriptMapper scriptMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final SysUserMapper sysUserMapper;

    public PageResult<CarpoolPostVO> page(CarpoolQueryDTO query, Long userId) {
        boolean explicitStatus = query.getStatus() != null && !query.getStatus().isBlank();
        LambdaQueryWrapper<CarpoolPost> wrapper = Wrappers.<CarpoolPost>lambdaQuery()
                .eq(explicitStatus, CarpoolPost::getStatus,
                        explicitStatus ? CarpoolStatus.valueOf(query.getStatus().toUpperCase()) : null)
                .eq(query.getScriptId() != null, CarpoolPost::getScriptId, query.getScriptId())
                .eq(Boolean.TRUE.equals(query.getMine()), CarpoolPost::getUserId, userId)
                .like(query.getKeyword() != null && !query.getKeyword().isBlank(), CarpoolPost::getTitle,
                        query.getKeyword());
        if (!explicitStatus) {
            // 默认不展示已关闭/已过期的帖子，否则升序后它们会占据前排
            wrapper.ne(CarpoolPost::getStatus, CarpoolStatus.CLOSED)
                    .ge(CarpoolPost::getPlayDate, LocalDate.now());
        }
        // 默认按开局日期升序（最近的在前）→ id 升序；显式传排序时以传参为准
        Page<CarpoolPost> page;
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page = new Page<>(query.currentPage(), query.pageSize());
            // 纯按开局日期升序，置顶帖不再插队，否则会破坏「就近优先」
            page.addOrder(com.baomidou.mybatisplus.core.metadata.OrderItem.asc("play_date"));
            page.addOrder(com.baomidou.mybatisplus.core.metadata.OrderItem.asc("id"));
        } else {
            page = query.toPage(CarpoolPost.class, "play_date");
        }
        page = carpoolPostMapper.selectPage(page, wrapper);
        // 批量加载剧本 / 时段 / 发帖人，避免逐行查询；此前直接传 null，导致昵称、头像、剧本名全为空
        List<CarpoolPost> records = page.getRecords();
        Map<Long, Script> scripts = loadScripts(records);
        Map<Long, TimeSlot> slots = loadSlots(records);
        Map<Long, SysUser> users = loadUsers(records);
        return PageResult.of(page, post -> toVo(post, userId,
                scripts.get(post.getScriptId()),
                slots.get(post.getTimeSlotId()),
                users.get(post.getUserId())));
    }

    private Map<Long, Script> loadScripts(List<CarpoolPost> posts) {
        List<Long> ids = posts.stream().map(CarpoolPost::getScriptId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return scriptMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Script::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, TimeSlot> loadSlots(List<CarpoolPost> posts) {
        List<Long> ids = posts.stream().map(CarpoolPost::getTimeSlotId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return timeSlotMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(TimeSlot::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, SysUser> loadUsers(List<CarpoolPost> posts) {
        List<Long> ids = posts.stream().map(CarpoolPost::getUserId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
    }

    public CarpoolPostVO detail(Long id, Long userId) {
        CarpoolPost post = require(id);
        post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
        carpoolPostMapper.updateById(post);
        Script script = post.getScriptId() == null ? null : scriptMapper.selectById(post.getScriptId());
        TimeSlot slot = post.getTimeSlotId() == null ? null : timeSlotMapper.selectById(post.getTimeSlotId());
        SysUser author = post.getUserId() == null ? null : sysUserMapper.selectById(post.getUserId());
        return toVo(post, userId, script, slot, author);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(CarpoolSaveDTO dto, Long userId) {
        CarpoolPost post = new CarpoolPost();
        post.setPostNo(IdGenerator.next(IdGenerator.CARPOOL));
        post.setUserId(userId);
        post.setTitle(dto.getTitle());
        post.setContent(dto.getContent());
        post.setScriptId(dto.getScriptId());
        post.setPlayDate(dto.getPlayDate());
        post.setTimeSlotId(dto.getTimeSlotId());
        post.setNeedPlayers(dto.getNeedPlayers());
        post.setContact(dto.getContact());
        post.setStatus(CarpoolStatus.RECRUITING);
        post.setExpireAt(dto.getPlayDate() == null ? LocalDateTime.now().plusDays(7)
                : dto.getPlayDate().atTime(23, 59));
        post.setViewCount(0);
        post.setReplyCount(0);
        post.setTopFlag(0);
        carpoolPostMapper.insert(post);
        return post.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, String status, Long userId, boolean admin) {
        CarpoolPost post = require(id);
        if (!admin && !Objects.equals(post.getUserId(), userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能修改自己发布的帖子");
        }
        CarpoolStatus target;
        try {
            target = CarpoolStatus.valueOf(status.toUpperCase());
        } catch (Exception e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的帖子状态: " + status);
        }
        if (post.getStatus() == CarpoolStatus.CANCELLED && target != CarpoolStatus.CANCELLED) {
            throw new BizException(ErrorCode.CARPOOL_STATUS_ILLEGAL, "已取消的帖子不可恢复");
        }
        post.setStatus(target);
        carpoolPostMapper.updateById(post);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long reply(Long postId, CarpoolReplyDTO dto, Long userId) {
        CarpoolPost post = require(postId);
        if (!post.getStatus().open()) {
            throw new BizException(ErrorCode.CARPOOL_STATUS_ILLEGAL,
                    "帖子状态为「" + post.getStatus().getLabel() + "」，无法回复");
        }
        CarpoolReply reply = new CarpoolReply();
        reply.setPostId(postId);
        reply.setUserId(userId);
        reply.setContent(dto.getContent());
        carpoolReplyMapper.insert(reply);
        post.setReplyCount((post.getReplyCount() == null ? 0 : post.getReplyCount()) + 1);
        carpoolPostMapper.updateById(post);
        return reply.getId();
    }

    public List<CarpoolReplyVO> replies(Long postId) {
        List<CarpoolReply> replies = carpoolReplyMapper.selectList(Wrappers.<CarpoolReply>lambdaQuery()
                .eq(CarpoolReply::getPostId, postId).orderByAsc(CarpoolReply::getId));
        Map<Long, SysUser> users = replies.isEmpty() ? Map.of()
                : sysUserMapper.selectBatchIds(replies.stream().map(CarpoolReply::getUserId).distinct().toList())
                        .stream().collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        return replies.stream().map(reply -> {
            CarpoolReplyVO vo = new CarpoolReplyVO();
            vo.setId(reply.getId());
            vo.setPostId(reply.getPostId());
            vo.setUserId(reply.getUserId());
            vo.setContent(reply.getContent());
            vo.setCreatedAt(reply.getCreatedAt());
            SysUser user = users.get(reply.getUserId());
            if (user != null) {
                vo.setUserNickname(user.getNickname());
                vo.setUserAvatar(user.getAvatar());
            }
            return vo;
        }).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        carpoolPostMapper.deleteById(id);
    }

    private CarpoolPost require(Long id) {
        CarpoolPost post = carpoolPostMapper.selectById(id);
        if (post == null) {
            throw new BizException(ErrorCode.CARPOOL_NOT_FOUND);
        }
        return post;
    }

    private CarpoolPostVO toVo(CarpoolPost post, Long userId, Script script, TimeSlot slot, SysUser user) {
        CarpoolPostVO vo = new CarpoolPostVO();
        vo.setId(post.getId());
        vo.setPostNo(post.getPostNo());
        vo.setUserId(post.getUserId());
        vo.setTitle(post.getTitle());
        vo.setContent(post.getContent());
        vo.setScriptId(post.getScriptId());
        vo.setPlayDate(post.getPlayDate());
        vo.setTimeSlotId(post.getTimeSlotId());
        vo.setNeedPlayers(post.getNeedPlayers());
        vo.setContact(post.getContact());
        vo.setStatus(post.getStatus() == null ? null : post.getStatus().getCode());
        vo.setStatusLabel(post.getStatus() == null ? null : post.getStatus().getLabel());
        vo.setExpireAt(post.getExpireAt());
        vo.setViewCount(post.getViewCount());
        vo.setReplyCount(post.getReplyCount());
        vo.setCreatedAt(post.getCreatedAt());
        vo.setOwner(userId != null && userId.equals(post.getUserId()));
        if (script != null) {
            vo.setScriptName(script.getName());
        }
        if (slot != null) {
            vo.setTimeSlotName(slot.getName());
        }
        if (user != null) {
            vo.setUserNickname(user.getNickname());
            vo.setUserAvatar(user.getAvatar());
        }
        return vo;
    }
}
