package com.jubensha.store.auth.vo;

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

/**
 * 登录结果
 */
@Data
public class LoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** JWT 访问令牌（docs/03 约定的规范字段名） */
    private String token;

    /** 兼容别名，与 token 取值相同 */
    private String accessToken;

    private String tokenType;
    private Long expiresIn;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private String userType;
    private Set<String> roles;
    private Set<String> permissions;
}
