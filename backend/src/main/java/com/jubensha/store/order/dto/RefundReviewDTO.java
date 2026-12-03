package com.jubensha.store.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;

/** 门店审核退款申请 */
@Data
public class RefundReviewDTO implements Serializable {

    /** 是否同意，false=拒绝 */
    private Boolean approved;

    /** 审核备注（拒绝原因），可空 */
    @Schema(description = "审核备注，拒绝时建议填写原因")
    private String note;
}
