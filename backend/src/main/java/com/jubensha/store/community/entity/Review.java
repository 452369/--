package com.jubensha.store.community.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.community.enums.ReviewStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 剧本评价（必须关联已完成订单）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cm_review")
public class Review extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private Long sessionId;
    private Long scriptId;
    private Long dmId;
    private Long userId;

    /** 剧本评分 1-5 */
    private Integer score;
    /** DM 评分 1-5 */
    private Integer dmScore;

    private String content;
    /** 是否含剧透，前端默认折叠 */
    private Integer isSpoiler;
    private String images;
    private Integer likeCount;
    private Integer replyCount;
    private ReviewStatus status;
}
