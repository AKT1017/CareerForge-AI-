package com.it.job_ai_platform.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类 — 创建和解析 Access Token / Refresh Token
 *
 * <p>使用 HMAC-SHA256 对称签名，密钥由配置传入。</p>
 */
public class JwtUtils {

    private static final String ISSUER = "CareerForge-AI";

    private JwtUtils() {
    }

    /**
     * 生成 signing key
     */
    public static SecretKey signingKey(String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 创建 Access Token
     *
     * @param secret  密钥
     * @param userId  用户 ID
     * @param role    用户角色
     * @param expireMs 过期毫秒数
     * @return JWT token 字符串
     */
    public static String generateAccessToken(String secret, Long userId, String role, long expireMs) {
        Date now = new Date();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(userId))
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMs))
                .signWith(signingKey(secret))
                .compact();
    }

    /**
     * 创建 Access Token（使用默认过期时间）
     */
    public static String generateAccessToken(String secret, Long userId, String role) {
        return generateAccessToken(secret, userId, role, 2 * 60 * 60 * 1000L);
    }

    /**
     * 创建 Refresh Token
     */
    public static String generateRefreshToken(String secret, Long userId) {
        Date now = new Date();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(userId))
                .claim("type", "refresh")
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 7 * 24 * 60 * 60 * 1000L))
                .signWith(signingKey(secret))
                .compact();
    }

    /**
     * 解析 JWT，返回 Claims
     *
     * @param secret 密钥
     * @param token  JWT 字符串
     * @return Claims，解析失败返回 null
     */
    public static Claims parseToken(String secret, String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey(secret))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException e) {
            return null;
        }
    }

    /**
     * 从 Claims 中提取用户 ID
     */
    public static Long getUserId(Claims claims) {
        if (claims == null) return null;
        return Long.valueOf(claims.getSubject());
    }

    /**
     * 从 Claims 中提取角色
     */
    public static String getRole(Claims claims) {
        if (claims == null) return null;
        return claims.get("role", String.class);
    }

    /**
     * 检查是否是 Refresh Token
     */
    public static boolean isRefreshToken(Claims claims) {
        return claims != null && "refresh".equals(claims.get("type"));
    }
}
