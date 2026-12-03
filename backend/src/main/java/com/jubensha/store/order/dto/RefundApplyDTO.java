package com.jubensha.store.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.io.Serializable;

/** 用户提交退款申请 */
@Data
public class RefundApplyDTO implements Serializable {

    @NotBlank(message = "请填写退款原因")
    @Size(max = 200, message = "退款原因最长 200 字")
    private String reason;
}
