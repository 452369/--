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
 * 评价
 */
@Data
public class ReviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long orderId;
    private Long scriptId;
    private String scriptName;
    private String scriptCover;
    private Long dmId;
    private String dmName;
    private Long userId;
    private String userNickname;
    private String userAvatar;
    private Integer score;
    private Integer dmScore;
    private String content;
    private Integer isSpoiler;
    private List<String> images;
    private Integer likeCount;
    private Integer replyCount;
    private String status;
    private String statusLabel;
    /** 当前用户是否已点赞 */
    private Boolean liked;
    private LocalDateTime createdAt;
}
