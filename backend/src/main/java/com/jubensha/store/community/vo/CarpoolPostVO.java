package com.jubensha.store.community.vo;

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
 * 拼车帖
 */
@Data
public class CarpoolPostVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String postNo;
    private Long userId;
    private String userNickname;
    private String userAvatar;
    private String title;
    private String content;
    private Long scriptId;
    private String scriptName;
    private LocalDate playDate;
    private Long timeSlotId;
    private String timeSlotName;
    private Integer needPlayers;
    private String contact;
    private String status;
    private String statusLabel;
    private LocalDateTime expireAt;
    private Integer viewCount;
    private Integer replyCount;
    private Boolean owner;
    private LocalDateTime createdAt;
}
