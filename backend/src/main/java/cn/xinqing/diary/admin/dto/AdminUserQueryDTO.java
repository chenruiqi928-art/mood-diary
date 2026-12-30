package cn.xinqing.diary.admin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理员用户列表查询参数
 * 支持用户名搜索、状态筛选和分页
 */
@Getter
@Setter
public class AdminUserQueryDTO {

    // 当前页码
    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码不能小于1")
    private Integer page = 1;

    // 每页显示数量
    @NotNull(message = "每页数量不能为空")
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    // 用户名搜索关键词
    @Size(max = 50, message = "搜索关键词不能超过50个字符")
    private String keyword;

    // 账号状态：0禁用，1正常，null表示全部
    @Min(value = 0, message = "账号状态不正确")
    @Max(value = 1, message = "账号状态不正确")
    private Integer status;
}
