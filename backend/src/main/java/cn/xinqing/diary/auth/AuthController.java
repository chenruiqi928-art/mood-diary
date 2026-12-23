package cn.xinqing.diary.auth;

import cn.xinqing.diary.auth.dto.RegisterDTO;
import cn.xinqing.diary.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import cn.xinqing.diary.auth.dto.LoginDTO;
import cn.xinqing.diary.auth.vo.LoginVO;
import java.util.Optional;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * 用户认证控制层
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 用户注册接口
     */
    @PostMapping("/register")
    public ResponseEntity<Result<Void>> register(
            @Valid @RequestBody RegisterDTO dto) {

        // 调用注册业务逻辑
        boolean success = authService.register(dto);

        // 用户名重复，返回 HTTP 409
        if (!success) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Result.error(409, "用户名已存在"));
        }

        // 注册成功
        return ResponseEntity.ok(Result.success());
    }
    /**
     * 用户登录接口
     */
    @PostMapping("/login")
    public ResponseEntity<Result<LoginVO>> login(
            @Valid @RequestBody LoginDTO dto) {

        // 1. 调用登录业务逻辑
        Optional<LoginVO> result = authService.login(dto);

        // 2. 登录失败，返回 HTTP 401
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Result.error(401, "登录失败，请检查账号和密码"));
        }

        // 3. 登录成功，返回 Token 和用户信息
        return ResponseEntity.ok(Result.success(result.get()));
    }
    /**
     * 用户退出登录接口
     */
    @PostMapping("/logout")
    public ResponseEntity<Result<Void>> logout(
            @AuthenticationPrincipal Jwt jwt) {

        // 获取当前登录令牌的唯一编号
        String tokenId = jwt.getId();

        // 调用退出登录业务
        authService.logout(tokenId);

        // 返回退出成功
        return ResponseEntity.ok(Result.success());
    }
}