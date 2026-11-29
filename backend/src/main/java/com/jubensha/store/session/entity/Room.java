package com.jubensha.store.session.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 房间/包间。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("op_room")
public class Room extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private Integer capacity;
    /** NORMAL / IMMERSIVE / VIP */
    private String roomType;
    private String devices;

    /**
     * 房间状态：0 停用 / 1 启用 / 2 维护中。
     * <p>注意：数据库列是 TINYINT，因此这里必须是 Integer；
     * 若声明为枚举，MyBatis-Plus 会发出 {@code status = 'ENABLED'}，MySQL 将其转为 0，导致永远查不到数据。</p>
     */
    private Integer status;

    private String remark;
}
