package com.it.job_ai_platform.user.config;

import com.it.job_ai_platform.common.constant.AuthConstants;
import com.it.job_ai_platform.common.util.JwtUtils;
import com.it.job_ai_platform.common.util.UserContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 从请求中提取用户信息，设置到 ThreadLocal
 *
 * <p>
 * 优先读取网关注入的 {@code X-User-Id} 头（网关已验签），
 * 没有则直接解析 Authorization 头中的 JWT（直连场景）。
 * </p>
 */
@Slf4j
@Component
@Order(1)
public class UserContextFilter implements Filter {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;

        try {
            Long userId = null;
            String role = null;

            // 方式1：从网关注入的请求头读取
            String userIdStr = httpRequest.getHeader(AuthConstants.USER_ID_HEADER);
            if (userIdStr != null) {
                userId = Long.valueOf(userIdStr);
                role = httpRequest.getHeader(AuthConstants.USER_ROLE_HEADER);
            } else {
                // 方式2：直连场景，直接解析 JWT
                String authHeader = httpRequest.getHeader(AuthConstants.TOKEN_HEADER);
                if (authHeader != null && authHeader.startsWith(AuthConstants.TOKEN_PREFIX)) {
                    String token = authHeader.substring(AuthConstants.TOKEN_PREFIX.length()).trim();
                    Claims claims = JwtUtils.parseToken(jwtSecret, token);
                    if (claims != null && !JwtUtils.isRefreshToken(claims)) {
                        userId = JwtUtils.getUserId(claims);
                        role = JwtUtils.getRole(claims);
                    }
                }
            }

            if (userId != null) {
                UserContext.setUserId(userId);
            }
            if (role != null) {
                UserContext.setRole(role);
            }

            chain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }
}
