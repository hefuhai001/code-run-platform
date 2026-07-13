package com.hfh.api.modules.auth.service;

/**
 * 邮箱验证码服务接口
 */
public interface EmailCodeService {

    /**
     * 发送注册验证码
     */
    void sendRegisterCode(String email);

    /**
     * 校验验证码，校验成功后删除缓存
     */
    boolean verifyCode(String email, String code);
}
