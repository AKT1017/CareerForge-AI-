package com.it.job_ai_platform.common.constant;

/**
 * 认证相关常量
 */
public interface AuthConstants {

    String TOKEN_HEADER = "Authorization";
    String TOKEN_PREFIX = "Bearer ";
    String USER_ID_HEADER = "X-User-Id";
    String USER_ROLE_HEADER = "X-User-Role";

    /** JWT 过期时间（毫秒），默认 2 小时 */
    long ACCESS_TOKEN_EXPIRE_MS = 2 * 60 * 60 * 1000L;
    /** Refresh Token 过期时间（毫秒），默认 7 天 */
    long REFRESH_TOKEN_EXPIRE_MS = 7 * 24 * 60 * 60 * 1000L;

    /** 网关白名单路径 */
    String[] WHITE_LIST = {
            "/v1/auth/login",
            "/v1/auth/refresh",
            "/actuator/health",
            "/actuator/ping"
    };
}
