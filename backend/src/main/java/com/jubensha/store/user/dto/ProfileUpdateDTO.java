package com.jubensha.store.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 个人资料更新（PATCH 语义：字段为空表示不修改）。
 */
@Data
@Schema(name = "ProfileUpdateDTO", description = "个人资料更新")
public class ProfileUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "昵称", example = "推理狂魔")
    @Size(min = 1, max = 20, message = "昵称长度需在 1-20 个字符之间")
    private String nickname;

    @Schema(description = "性别 0未知 1男 2女", example = "1")
    @Min(value = 0, message = "性别取值不合法")
    @Max(value = 2, message = "性别取值不合法")
    private Integer gender;

    @Schema(description = "个性签名", example = "只玩硬核本")
    @Size(max = 60, message = "个性签名最多 60 个字")
    private String signature;

    /**
     * 头像：只接受两种来源——
     * 预设插画 preset:N，或本系统上传后返回的地址。
     * 不允许外链，避免被塞入任意 URL 做第三方追踪/盗链。
     */
    @Schema(description = "头像：preset:N 或本系统上传地址", example = "preset:3")
    @Pattern(
            regexp = "^preset:\\d{1,2}$|^/api/v1/files/avatar/[A-Za-z0-9._-]+\\.(jpg|png|gif|webp)$",
            message = "头像格式不合法"
    )
    private String avatar;

    @Schema(description = "手机号", example = "13700000021")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
