package com.hfh.api.modules.auth.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hfh.api.modules.auth.entity.User;

/**
 * 用户服务接口
 */
public interface UserService extends IService<User> {

    User findByUsername(String username);

    User findByEmail(String email);
}
