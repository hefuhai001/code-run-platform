package com.hfh.api.modules.auth.service;

/**
 * 滑块验证码服务接口
 */
public interface CaptchaService {

    /**
     * 校验滑块验证票据
     */
    boolean verify(String ticket);
}
