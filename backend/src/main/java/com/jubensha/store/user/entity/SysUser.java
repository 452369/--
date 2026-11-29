package com.jubensha.store.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.jubensha.store.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 系统用户（玩家 / DM / 店员 / 管理员统一账号）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 加密后的密码，禁止输出到 VO */
    private String password;

    private String nickname;
    private String realName;
    private String phone;
    private String email;
    private String avatar;
    /** 个性签名 */
    private String signature;
    private Integer gender;

    /** 0 禁用 1 启用 */
    private Integer status;

    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    private String remark;

    @Version
    private Integer version;
}
