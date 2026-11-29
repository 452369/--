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
 * 当前登录用户信息
 */
@Data
public class UserInfoVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户 ID（规范字段名） */
    private Long id;

    /** 兼容别名，与 id 取值相同 */
    private Long userId;

    private String username;
    private String nickname;
    private String realName;
    private String avatar;
    private String signature;
    private Integer gender;
    private String phone;
    private String email;
    private Integer status;
    private Set<String> roles;
    private Set<String> permissions;
    /** 若当前账号是 DM，则为 DM 档案 ID */
    private Long dmId;
    /** 若当前账号开通会员，则为会员 ID */
    private Long memberId;
    private String memberLevelName;
    private BigDecimal memberBalance;
    private Integer memberPoints;
}
