package com.jubensha.store.dm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.dm.enums.DmLevel;
import com.jubensha.store.dm.enums.DmWorkStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DM 档案。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dm_profile")
public class DmProfile extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private String dmNo;
    /** 艺名（对外展示） */
    private String stageName;
    private String avatar;
    private String phone;
    private Integer gender;

    private DmLevel level;

    /** 擅长题材，逗号分隔的 ScriptCategory code */
    private String goodGenres;
    private String intro;
    private BigDecimal sessionPrice;

    private BigDecimal rating;
    private Integer ratingCount;
    private Integer totalSessions;
    private Integer totalPlayers;
    /** 好评率（%） */
    private BigDecimal goodRate;

    /** 场间最小休息间隔（分钟），排班冲突检测使用 */
    private Integer restMinutes;

    private DmWorkStatus workStatus;
    private LocalDate entryDate;

    @Version
    private Integer version;
}
