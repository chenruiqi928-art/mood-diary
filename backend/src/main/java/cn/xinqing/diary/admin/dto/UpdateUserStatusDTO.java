package cn.xinqing.diary.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理员修改用户状态请求参数
 */
@Getter
@Setter
public class UpdateUserStatusDTO {

    // 0表示禁用，1表示启用
    @NotNull(message = "用户状态不能为空")
    @Min(value = 0, message = "用户状态不正确")
    @Max(value = 1, message = "用户状态不正确")
    private Integer status;
}
