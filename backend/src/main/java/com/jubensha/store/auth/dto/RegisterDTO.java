package com.jubensha.store.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Map;
import com.jubensha.store.common.result.PageQuery;

/**
 * 玩家注册入参
 */
@Data
public class RegisterDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "请输入账号") @Size(min = 4, max = 32, message = "账号长度需在 4-32 位之间")
    private String username;

    @NotBlank(message = "请输入密码") @Size(min = 6, max = 32, message = "密码长度需在 6-32 位之间")
    private String password;

    /** 可选：不填默认使用账号 */
    @Size(max = 32, message = "昵称最长 32 位")
    private String nickname;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** 图形验证码会话 key（GET /auth/captcha 返回） */
    @NotBlank(message = "请刷新图形验证码")
    private String captchaKey;

    /** 用户输入的图形验证码答案 */
    @NotBlank(message = "请输入图形验证码")
    private String captchaCode;
}
