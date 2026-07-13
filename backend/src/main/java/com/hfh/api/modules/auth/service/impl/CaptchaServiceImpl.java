package com.hfh.api.modules.auth.service.impl;

import com.hfh.api.modules.auth.service.CaptchaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 滑块验证码服务实现（模拟实现，可替换为极验/腾讯云等真实校验）
 */
@Slf4j
@Service
public class CaptchaServiceImpl implements CaptchaService {

    @Override
    public boolean verify(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return false;
        }
        // 模拟：票据以 "valid:" 开头即通过
        // 生产环境应调用极验/腾讯云/阿里云等二次验证接口
        return ticket.startsWith("valid:");
    }
}
