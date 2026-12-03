package com.jubensha.store.system.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 联系方式（门店 / 客服），全部来自 sys_config。
 */
@Data
@Schema(description = "联系方式")
public class ContactVO {

    @Schema(description = "门店名称")
    private String storeName;

    @Schema(description = "门店电话")
    private String storePhone;

    @Schema(description = "门店地址")
    private String storeAddress;

    @Schema(description = "营业时间")
    private String storeHours;

    @Schema(description = "客服电话")
    private String servicePhone;

    @Schema(description = "客服微信")
    private String serviceWechat;

    @Schema(description = "客服服务时间")
    private String serviceHours;
}
