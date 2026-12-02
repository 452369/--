package com.jubensha.store.group.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Map;

/**
 * 拼局列表项
 */
@Data
public class GroupVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String groupNo;
    private Long scriptId;
    private String scriptName;
    private String scriptCover;
    private String category;
    private String categoryLabel;
    private Integer difficulty;
    private Integer durationMinutes;
    private Long initiatorId;
    private String initiatorNickname;
    private String initiatorAvatar;
    private LocalDate groupDate;
    private Long timeSlotId;
    private String timeSlotName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Long roomId;
    private String roomName;
    private Integer needPlayers;
    private Integer minPlayers;
    private Integer currentPlayers;
    /** 已支付人数：名额锁定以支付为准 */
    private Integer paidPlayers;
    private BigDecimal pricePerPerson;
    private String status;
    private String statusLabel;
    private LocalDateTime deadlineAt;
    /** 距离截止时间的剩余秒数，用于前端倒计时 */
    private Long remainSeconds;
    /** 当前登录用户是否已报名 */
    private Boolean joined;
    /** 当前登录用户是否为发起人 */
    private Boolean owner;
    private String remark;

    /**
     * 已报名成员（列表页也会返回，用于头像堆叠）。
     * 列表场景由 GroupService 批量填充，避免 N+1 查询。
     */
    private List<GroupMemberVO> members;
}
