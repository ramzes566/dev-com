package com.y1.community.user.service;

import com.y1.community.user.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * 写操作前的账号状态校验：禁言（1）和封禁（2）都不允许写。
 * 封禁在登录时已被拦住，这里主要挡持有效 access token 的禁言用户。
 */
@Component
public class UserWriteGuard {

    public void requireCanWrite(User user) {
        if (Integer.valueOf(2).equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号已被封禁");
        }
        if (Integer.valueOf(1).equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号已被禁言，无法进行该操作");
        }
    }
}
