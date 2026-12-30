package cn.xinqing.diary.user.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 用户个人资料返回对象
 * 仅返回前端展示所需的信息
 */
@Getter
@Setter
public class UserProfileVO {

    // 用户名
    private String username;

    // 用户昵称
    private String nickname;
}
