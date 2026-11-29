package com.jubensha.store.member.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员。
 * <p>余额与积分只能通过 MemberService 的专用方法变更，并同步写入流水。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mm_member")
public class Member extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private String memberNo;
    private Long levelId;

    /** 储值本金（可退） */
    private BigDecimal balance;
    /** 赠送金（不可退，扣款优先） */
    private BigDecimal giftBalance;

    private Integer points;
    private BigDecimal totalRecharge;
    /** 累计消费（实付口径），复购率与等级升级依据 */
    private BigDecimal totalConsume;
    private Integer totalSessions;

    /** 0 冻结 1 正常 */
    private Integer status;

    private LocalDateTime joinAt;

    @Version
    private Integer version;
}
