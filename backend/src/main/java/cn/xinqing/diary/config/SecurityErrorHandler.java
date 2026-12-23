package cn.xinqing.diary.config;

import cn.xinqing.diary.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Spring Security 统一异常处理器
 */
@Component
@RequiredArgsConstructor
public class SecurityErrorHandler
        implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    /**
     * 处理认证失败
     * 未登录、Token 无效或过期等情况
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException {

        response.setHeader("WWW-Authenticate", "Bearer");

        writeError(response, 401, "请先登录或重新登录");
    }

    /**
     * 处理权限不足
     * 已登录，但没有对应的访问权限
     */
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception) throws IOException {

        writeError(response, 403, "无权访问该资源");
    }

    /**
     * 将错误信息统一转换成 JSON 格式
     */
    private void writeError(
            HttpServletResponse response,
            int code,
            String message) throws IOException {

        // 设置 HTTP 状态码
        response.setStatus(code);

        // 设置响应格式和字符编码
        response.setContentType("application/json;charset=UTF-8");

        // 将 Result 对象转换成 JSON 并返回给前端
        response.getWriter().write(
                objectMapper.writeValueAsString(
                        Result.error(code, message)
                )
        );
    }
}