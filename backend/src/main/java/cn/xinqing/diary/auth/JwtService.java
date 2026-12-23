package cn.xinqing.diary.auth;

import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JWT 令牌签发与校验服务
 */
@Service
public class JwtService {

    // 定义令牌签发方
    private static final String ISSUER = "mood-diary";

    //生命：
    // JWT 编码器
    private final JwtEncoder encoder;

    // JWT 解码器
    private final JwtDecoder decoder;

    // 保存当前有效的令牌编号及其过期时间
    private final ConcurrentHashMap<String, Instant> activeTokens =
            new ConcurrentHashMap<>();

    /**
     * 初始化 JWT 编码器和解码器
     */
    public JwtService(@Value("${JWT_SECRET}") String secret) {

        // 读取并解码密钥
        byte[] bytes = Base64.getDecoder().decode(secret);

        // 检查密钥长度
        if (bytes.length != 32) {
            throw new IllegalArgumentException("JWT 密钥必须为 32 字节");
        }

        // 创建签名密钥
        var key = new SecretKeySpec(bytes, "HmacSHA256");

        // 创建 JWT 编码器
        encoder = NimbusJwtEncoder.withSecretKey(key)
                .algorithm(MacAlgorithm.HS256)
                .build();

        // 创建 JWT 解码器
        var verifier = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // 校验令牌签发方和时间
        verifier.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(ISSUER)
        );

        decoder = verifier;
    }

    /**
     * 生成 JWT 令牌
     */
    /**
     * 生成 JWT 令牌，并登记到有效令牌白名单
     */
    public String issue(long userId, LocalDateTime updateTime) {

        // 1. 获取当前时间
        Instant now = Instant.now();

        // 2. 清理已经过期的令牌
        activeTokens.values().removeIf(
                exp -> !exp.isAfter(now)
        );

        // 3. 生成唯一令牌编号
        String tokenId = UUID.randomUUID().toString();

        // 4. 设置令牌有效期为一小时
        Instant expiresAt = now.plusSeconds(3600);

        // 5. 构建 JWT 载荷
        var claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(Long.toString(userId))
                .id(tokenId)
                .claim("userVersion", updateTime.toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();

        // 6. 指定签名算法
        var header = JwsHeader.with(MacAlgorithm.HS256)
                .build();

        // 7. 生成 Token
        String token = encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        // 8. 将令牌编号加入白名单
        activeTokens.put(tokenId, expiresAt);

        return token;
    }

    /**
     * 校验并解析 JWT 令牌
     */
    public Jwt verify(String token) {

        // 验证签名、签发方和时间
        Jwt jwt = decoder.decode(token);

        // 检查有效期及必要身份信息
        if (jwt.getExpiresAt() == null
            || !jwt.getExpiresAt().isAfter(Instant.now())
            || jwt.getSubject() == null
            || jwt.getId() == null
            || !activeTokens.containsKey(jwt.getId())) {

        throw new BadJwtException("登录凭证无效");
    }
        return jwt;
    }
    /**
     * 撤销指定令牌，使其立即失效
     */
    public void revoke(String tokenId) {
        activeTokens.remove(tokenId);
    }
}