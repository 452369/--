package com.jubensha.store.auth.vo;

import lombok.Data;

/**
 * 图形验证码（注册防刷）
 */
@Data
public class CaptchaVO {

    /** 验证码会话 key，注册时原样回传 */
    private String captchaKey;

    /** PNG base64（data URL），可直接放 <img src> */
    private String image;
}
