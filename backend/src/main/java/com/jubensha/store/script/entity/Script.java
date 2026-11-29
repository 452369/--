package com.jubensha.store.script.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.script.enums.ScriptCategory;
import com.jubensha.store.script.enums.ScriptStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 剧本。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sc_script")
public class Script extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 剧本编号，门店内部唯一标识 */
    private String code;

    private String name;

    private ScriptCategory category;

    /** 难度 1-5 */
    private Integer difficulty;

    private Integer minPlayers;
    private Integer maxPlayers;

    /** 时长（分钟） */
    private Integer durationMinutes;

    /** 单人价格 */
    private BigDecimal price;

    /** 划线价 */
    private BigDecimal originalPrice;

    private String cover;
    /** 轮播图，逗号分隔 */
    private String images;
    /** 标签，逗号分隔 */
    private String tags;

    private String author;
    private String publisher;
    private String intro;
    private String background;

    private ScriptStatus status;

    /** 库存套数 */
    private Integer stock;

    private Integer heat;
    private BigDecimal rating;
    private Integer ratingCount;
    private Integer salesCount;
    private Integer playerCount;
    private Integer recommended;
    private LocalDateTime publishAt;

    @Version
    private Integer version;
}
