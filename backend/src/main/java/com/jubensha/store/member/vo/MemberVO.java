package com.jubensha.store.member.vo;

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
 * 会员列表项
 */
@Data
public class MemberVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private String memberNo;
    private String nickname;
    private String avatar;
    private String phone;
    private Long levelId;
    private String levelName;
    private String levelCode;
    private BigDecimal discountRate;
    private BigDecimal balance;
    private BigDecimal giftBalance;
    private Integer points;
    private BigDecimal totalRecharge;
    private BigDecimal totalConsume;
    private Integer totalSessions;
    private Integer status;
    private LocalDateTime joinAt;
}
