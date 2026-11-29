package com.jubensha.store.community.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.community.enums.CarpoolStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 拼车广场帖子。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cm_carpool_post")
public class CarpoolPost extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String postNo;
    private Long userId;
    private String title;
    private String content;

    private Long scriptId;
    private LocalDate playDate;
    private Long timeSlotId;

    /** 还缺几人 */
    private Integer needPlayers;
    private String contact;

    private CarpoolStatus status;
    private LocalDateTime expireAt;
    private Integer viewCount;
    private Integer replyCount;
    private Integer topFlag;
}
