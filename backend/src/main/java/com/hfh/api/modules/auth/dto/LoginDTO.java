package com.hfh.api.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求 DTO
 */
@Data
public class LoginDTO {

    @NotBlank(message = "用户名或邮箱不能为空")
    private String account;

    private String password;

    /**
     * 登录方式：password 或 email_code
     */
    private String type = "password";

    /**
     * 邮箱验证码（邮箱验证码登录时必填）
     */
    private String code;
}
