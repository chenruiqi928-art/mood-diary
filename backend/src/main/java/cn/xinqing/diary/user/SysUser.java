package cn.xinqing.diary.user;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 用户实体类，对应数据库 sys_user 表
 */
@Getter
@Setter
@TableName("sys_user")
public class SysUser {

    // 用户主键，自增
    @TableId(type = IdType.AUTO)
    private Long id;

    // 用户名
    private String username;

    // 密码哈希
    private String password;

    // 昵称
    private String nickname;

    // 用户角色：USER 普通用户，ADMIN 管理员
    private String role;

    // 账号状态：0 禁用，1 正常
    private Integer status;

    // 创建时间
    private LocalDateTime createTime;

    // 更新时间
    private LocalDateTime updateTime;
}
