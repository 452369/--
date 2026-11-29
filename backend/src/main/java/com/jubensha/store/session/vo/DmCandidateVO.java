package com.jubensha.store.session.vo;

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
 * 场次可选 DM 推荐结果
 */
@Data
public class DmCandidateVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long dmId;
    private String stageName;
    private String avatar;
    private String level;
    private String levelLabel;
    private BigDecimal rating;
    private Integer totalSessions;
    private BigDecimal goodRate;
    private List<String> goodGenres;
    /** 是否擅长本剧本题材 */
    private Boolean genreMatched;
    /** 是否存在排班冲突（true 则不可选） */
    private Boolean conflict;
    private String conflictReason;
    /** 综合推荐分：题材匹配 + 评分 + 场次负载 */
    private BigDecimal recommendScore;
}
