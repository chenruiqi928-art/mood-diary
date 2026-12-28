package cn.xinqing.diary.user;

import cn.xinqing.diary.common.Result;
import cn.xinqing.diary.user.dto.UpdateNicknameDTO;
import cn.xinqing.diary.user.dto.UpdatePasswordDTO;
import cn.xinqing.diary.user.vo.UserProfileVO;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

/**
 * 用户个人信息控制层
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 查询当前用户个人资料
     */
    @GetMapping("/profile")
    public ResponseEntity<Result<UserProfileVO>> getProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {

        // 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 查询个人资料
        Optional<UserProfileVO> result =
                userService.getProfile(userId);

        if (result.isEmpty()) {
            return ResponseEntity.status(401)
                    .body(Result.error(401, "用户不存在或已被禁用"));
        }

        return ResponseEntity.ok(
                Result.success(result.get())
        );
    }

    /**
     * 修改当前用户昵称
     */
    @PutMapping("/profile")
    public ResponseEntity<Result<UserProfileVO>> updateNickname(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateNicknameDTO dto
    ) {

        // 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 修改昵称并获取最新资料
        Optional<UserProfileVO> result =
                userService.updateNickname(userId, dto);

        if (result.isEmpty()) {
            return ResponseEntity.status(401)
                    .body(Result.error(401, "用户不存在或已被禁用"));
        }

        return ResponseEntity.ok(
                Result.success(result.get())
        );
    }

    /**
     * 修改当前用户密码
     */
    @PutMapping("/password")
    public ResponseEntity<Result<Void>> updatePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdatePasswordDTO dto
    ) {

        // 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 执行修改密码业务
        UserService.PasswordResult result =
                userService.updatePassword(userId, dto);

        // 根据业务处理结果返回对应的HTTP响应
        return switch (result) {

            case SUCCESS ->
                    ResponseEntity.ok(Result.success());

            case USER_INVALID ->
                    ResponseEntity.status(401)
                            .body(Result.error(
                                    401,
                                    "用户不存在或已被禁用"
                            ));

            case OLD_PASSWORD_ERROR ->
                    ResponseEntity.badRequest()
                            .body(Result.error(
                                    400,
                                    "原密码错误"
                            ));

            case SAME_PASSWORD ->
                    ResponseEntity.badRequest()
                            .body(Result.error(
                                    400,
                                    "新密码不能与原密码相同"
                            ));

            case CONFLICT ->
                    ResponseEntity.status(409)
                            .body(Result.error(
                                    409,
                                    "用户信息已发生变化，请重新登录"
                            ));
        };
    }
}