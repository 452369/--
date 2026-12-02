package com.jubensha.store.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 核销入参：门店扫玩家订单二维码，或手工输入 8 位码。
 */
@Data
public class OrderCheckinDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "核销码，支持 JBS:XXXX 形式的二维码内容", example = "K7M2P9QX")
    @NotBlank(message = "请填写核销码")
    private String code;

    @Schema(description = "场次 ID（在某个场次下核销时传入，会校验订单归属该场次）")
    private Long sessionId;
}
