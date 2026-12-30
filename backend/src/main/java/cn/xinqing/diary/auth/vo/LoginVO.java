package cn.xinqing.diary.auth.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户登录成功后返回的数据
 */
@Getter
@AllArgsConstructor
public class LoginVO {

    // 身份认证令牌
    private String token;

    // 用户ID
    private Long userId;

    // 用户名
    private String username;

    // 昵称
    private String nickname;

    // 用户角色
    private String role;
}
