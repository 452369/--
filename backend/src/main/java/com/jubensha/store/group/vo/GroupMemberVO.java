package com.jubensha.store.group.vo;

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
 * 拼局成员
 */
@Data
public class GroupMemberVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private String nickname;
    private String avatar;
    private String memberRole;
    private String memberRoleLabel;
    private String status;
    private String statusLabel;
    private Long orderId;
    private LocalDateTime joinedAt;
    private Boolean leader;
}
