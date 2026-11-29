package com.jubensha.store.group.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.group.enums.GroupMemberRole;
import com.jubensha.store.group.enums.GroupMemberStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 拼局成员。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gp_group_member")
public class GroupMember extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long groupId;
    private Long userId;

    private GroupMemberRole memberRole;
    private GroupMemberStatus status;

    /** 该成员对应的订单（一人一单） */
    private Long orderId;

    private Integer seats;
    private LocalDateTime joinedAt;
    private LocalDateTime quitAt;
    private String remark;

    @Version
    private Integer version;
}
