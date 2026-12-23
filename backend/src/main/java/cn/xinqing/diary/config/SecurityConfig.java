package cn.xinqing.diary.config;

import cn.xinqing.diary.auth.JwtService;
import cn.xinqing.diary.user.SysUser;
import cn.xinqing.diary.user.UserMapper;
import jakarta.servlet.DispatcherType;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security 安全配置类
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final SecurityErrorHandler securityErrorHandler;

    /**
     * 配置安全过滤器链和接口访问权限
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            // 使用请求头携带 JWT，不使用 Cookie 认证
            .csrf(csrf -> csrf.disable())

            // 使用无状态认证，不保存登录 Session
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // 配置接口访问权限
            .authorizeHttpRequests(auth -> auth

                // 允许框架处理错误响应
                .dispatcherTypeMatchers(
                    DispatcherType.ERROR
                ).permitAll()

                // 注册、登录接口直接放行
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/register",
                    "/api/auth/login"
                ).permitAll()

                // 公共标签接口直接放行
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/tags"
                ).permitAll()

                // 管理员接口仅允许 ADMIN 访问
                .requestMatchers(
                    "/api/admin/**"
                ).hasRole("ADMIN")

                // 日记、统计、周报仅允许普通用户访问
                .requestMatchers(
                    "/api/diaries/**",
                    "/api/statistics/**",
                    "/api/reports/**"
                ).hasRole("USER")

                // 个人信息和退出登录需要认证
                .requestMatchers(
                    "/api/user/**",
                    "/api/auth/logout"
                ).authenticated()

                // 其他未声明的请求全部拒绝
                .anyRequest().denyAll()
            )

            // 配置认证失败和权限不足的异常处理
                .exceptionHandling(errors -> errors
                    .authenticationEntryPoint(securityErrorHandler)
                    .accessDeniedHandler(securityErrorHandler)
                )

                // 配置 JWT 认证
                .oauth2ResourceServer(server -> server

                    // 处理 Token 无效或过期
                    .authenticationEntryPoint(securityErrorHandler)

                    .jwt(jwt -> jwt
                        .decoder(jwtService::verify)
                        .jwtAuthenticationConverter(this::authenticate)
                    )
                );

        return http.build();
    }

    /**
     * 根据 JWT 获取用户身份，并查询最新账号状态和角色
     */
    private JwtAuthenticationToken authenticate(Jwt jwt) {

        long userId;

        // 1. 从 JWT 中获取用户 ID
        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException e) {
            throw new InvalidBearerTokenException("用户标识无效");
        }

        // 2. 查询数据库中的用户信息
        SysUser user = userMapper.selectById(userId);

        // 3. 检查用户是否存在、账号状态及用户信息版本
        if (user == null
                || !Integer.valueOf(1).equals(user.getStatus())
                || !user.getUpdateTime().toString()
                        .equals(jwt.getClaimAsString("userVersion"))) {

            throw new InvalidBearerTokenException("登录凭证无效");
        }

        // 4. 根据数据库中的角色创建权限对象
        var role = new SimpleGrantedAuthority(
                "ROLE_" + user.getRole()
        );

        // 5. 返回认证成功的用户身份
        return new JwtAuthenticationToken(jwt, List.of(role));
    }
}