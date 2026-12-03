package com.jubensha.store.script.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import com.jubensha.store.community.vo.ReviewVO;
import com.jubensha.store.group.vo.SlotVO;
import java.util.Set;
import java.util.Map;

/**
 * 剧本详情
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ScriptDetailVO extends ScriptVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<String> images;
    private String author;
    private String publisher;
    private String intro;
    private String background;
    private LocalDateTime publishAt;
    private List<ScriptRecordVO> records;
    private List<ReviewVO> recentReviews;
    /** 近 7 天可预约时段 */
    private List<SlotVO> availableSlots;
    /** 免费取消窗口（小时），取自 sys_config.order.cancel.free.hours */
    private Integer cancelFreeHours;
    /** 超时取消费率（0~1），取自 sys_config.order.cancel.fee.rate */
    private BigDecimal cancelFeeRate;
}
