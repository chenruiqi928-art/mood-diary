package cn.xinqing.diary.admin.vo;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理员用户列表返回对象
 * 仅展示账号管理所需的信息
 */
@Getter
@Setter
public class AdminUserVO {

    // 用户ID
    private Long id;

    // 用户名
    private String username;

    // 用户昵称
    private String nickname;

    // 账号状态
    private Integer status;

    // 注册时间
    private LocalDateTime createTime;
}
