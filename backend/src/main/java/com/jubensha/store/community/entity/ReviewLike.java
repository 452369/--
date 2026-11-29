package com.jubensha.store.community.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评价点赞（(reviewId, userId) 唯一，天然防重复点赞）。
 */
@Data
@TableName("cm_review_like")
public class ReviewLike implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reviewId;
    private Long userId;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
