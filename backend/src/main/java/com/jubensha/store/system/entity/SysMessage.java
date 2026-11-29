package com.jubensha.store.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import com.jubensha.store.system.enums.MessageType;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 站内消息。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_message")
public class SysMessage extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private MessageType msgType;
    private String title;
    private String content;
    private Long bizId;
    /** 0 未读 1 已读 */
    private Integer readFlag;
}
