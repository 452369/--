package com.jubensha.store.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 退款试算：用户申请退款前展示精确的退款金额与违约金，与门店审核时口径一致。
 */
@Data
public class RefundEstimateVO implements Serializable {

    /** 可退基数（实付-已退） */
    private BigDecimal refundable;
    /** 违约金 */
    private BigDecimal fee;
    /** 预计实退金额 */
    private BigDecimal actualRefund;
    /** 违约金比例 */
    private BigDecimal feeRate;
    /** 免费取消窗口（小时） */
    private Integer freeHours;
    /** 距开场小时数（null=无场次时间） */
    private Long hoursToSession;
    /** 是否收违约金 */
    private Boolean chargeFee;
}
