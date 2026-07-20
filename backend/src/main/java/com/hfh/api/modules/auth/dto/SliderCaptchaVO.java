package com.hfh.api.modules.auth.dto;

import lombok.Data;

/**
 * 滑块验证码响应 VO
 */
@Data
public class SliderCaptchaVO {

    /**
     * 验证token
     */
    private String token;

    /**
     * 背景图片Base64
     */
    private String backgroundImage;

    /**
     * 滑块图片Base64
     */
    private String sliderImage;

    /**
     * 滑块Y轴位置
     */
    private Integer sliderY;
}
