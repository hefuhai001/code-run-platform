package com.hfh.api.modules.auth.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.hfh.api.common.Result;
import com.hfh.api.modules.auth.dto.LoginDTO;
import com.hfh.api.modules.auth.dto.RegisterDTO;
import com.hfh.api.modules.auth.entity.User;
import com.hfh.api.modules.auth.service.CaptchaService;
import com.hfh.api.modules.auth.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证相关接口
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final CaptchaService captchaService;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody @Valid RegisterDTO dto) {
        if (!captchaService.verifyEmailCode(dto.getEmail(), dto.getCode())) {
            return Result.error("验证码错误或已过期");
        }
        if (userService.findByUsername(dto.getUsername()) != null) {
            return Result.error("用户名已存在");
        }
        if (userService.findByEmail(dto.getEmail()) != null) {
            return Result.error("邮箱已被注册");
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole("USER");
        user.setStatus(1);
        user.setEmailVerified(1);
        userService.save(user);

        StpUtil.login(user.getId());
        Map<String, Object> data = new HashMap<>();
        data.put("token", StpUtil.getTokenValue());
        data.put("user", user);
        return Result.ok(data);
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody @Valid LoginDTO dto) {
        User user = userService.findByUsername(dto.getAccount());
        if (user == null) {
            user = userService.findByEmail(dto.getAccount());
        }
        if (user == null) {
            return Result.error("用户名/邮箱不存在");
        }
        if (user.getStatus() == 0) {
            return Result.error("账号已被禁用");
        }

        if ("email_code".equals(dto.getType())) {
            if (dto.getCode() == null || dto.getCode().isBlank()) {
                return Result.error("请输入邮箱验证码");
            }
            if (!captchaService.verifyEmailCode(user.getEmail(), dto.getCode())) {
                return Result.error("验证码错误或已过期");
            }
        } else {
            if (dto.getPassword() == null || dto.getPassword().isBlank()) {
                return Result.error("请输入密码");
            }
            if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
                return Result.error("用户名/邮箱或密码错误");
            }
        }

        StpUtil.login(user.getId());
        Map<String, Object> data = new HashMap<>();
        data.put("token", StpUtil.getTokenValue());
        data.put("user", user);
        return Result.ok(data);
    }

    @GetMapping("/info")
    public Result<User> info() {
        Long userId = StpUtil.getLoginIdAsLong();
        return Result.ok(userService.getById(userId));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        StpUtil.logout();
        return Result.ok();
    }
}
