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
 * 登录入参
 */
@Data
public class LoginDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "登录账号", example = "player01")
    @NotBlank(message = "请输入账号")
    private String username;
    
    @Schema(description = "登录密码", example = "123456")
    @NotBlank(message = "请输入密码")
    private String password;
}
