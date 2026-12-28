package cn.xinqing.diary.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/**
 * 修改用户密码请求参数
 */
@Getter
@Setter
public class UpdatePasswordDTO {

    // 当前密码
    @NotBlank(message = "原密码不能为空")
    private String oldPassword;

    // 新密码
    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 64,
            message = "新密码长度必须为8到64位")
    private String newPassword;
}