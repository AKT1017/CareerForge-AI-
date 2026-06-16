package com.it.job_ai_platform.user.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.it.job_ai_platform.common.exception.BusinessException;
import com.it.job_ai_platform.common.model.LoginRequest;
import com.it.job_ai_platform.common.model.LoginResponse;
import com.it.job_ai_platform.common.model.UserVO;
import com.it.job_ai_platform.common.util.JwtUtils;
import com.it.job_ai_platform.user.entity.User;
import com.it.job_ai_platform.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import static com.it.job_ai_platform.common.constant.AuthConstants.ACCESS_TOKEN_EXPIRE_MS;
import static com.it.job_ai_platform.common.constant.AuthConstants.REFRESH_TOKEN_EXPIRE_MS;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;

    @Value("${jwt.secret}")
    private String jwtSecret;

    /**
     * 登录认证 — 校验用户名密码，返回 JWT
     */
    public LoginResponse login(LoginRequest request) {
        if (request.getUsername() == null || request.getPassword() == null) {
            throw BusinessException.unauthorized("用户名或密码不能为空");
        }

        User user = userMapper.selectOne(
                Wrappers.<User>lambdaQuery()
                        .eq(User::getUsername, request.getUsername())
        );

        if (user == null) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }

        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BusinessException.forbidden("账号已被禁用");
        }

        // 简单明文比对（生产环境应使用 BCryptPasswordEncoder）
        if (!user.getPassword().equals(request.getPassword())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }

        String accessToken = JwtUtils.generateAccessToken(jwtSecret, user.getId(), user.getRole(), ACCESS_TOKEN_EXPIRE_MS);
        String refreshToken = JwtUtils.generateRefreshToken(jwtSecret, user.getId());

        return new LoginResponse(accessToken, refreshToken, user.getId(), user.getRole());
    }

    /**
     * 刷新 Access Token
     */
    public LoginResponse refresh(String refreshToken) {
        var claims = JwtUtils.parseToken(jwtSecret, refreshToken);
        if (claims == null || !JwtUtils.isRefreshToken(claims)) {
            throw BusinessException.unauthorized("Invalid refresh token");
        }

        Long userId = JwtUtils.getUserId(claims);
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() != 1) {
            throw BusinessException.unauthorized("User not found or disabled");
        }

        String newAccessToken = JwtUtils.generateAccessToken(jwtSecret, user.getId(), user.getRole(), ACCESS_TOKEN_EXPIRE_MS);
        String newRefreshToken = JwtUtils.generateRefreshToken(jwtSecret, user.getId());

        return new LoginResponse(newAccessToken, newRefreshToken, user.getId(), user.getRole());
    }

    /**
     * 获取当前用户信息
     */
    public UserVO getCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRole(user.getRole());
        return vo;
    }
}
