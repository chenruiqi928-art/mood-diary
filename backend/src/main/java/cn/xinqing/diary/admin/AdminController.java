package cn.xinqing.diary.admin;

import cn.xinqing.diary.admin.vo.AdminDashboardVO;
import cn.xinqing.diary.common.Result;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cn.xinqing.diary.admin.dto.AdminUserQueryDTO;
import cn.xinqing.diary.admin.vo.AdminUserVO;
import cn.xinqing.diary.common.PageVO;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.ModelAttribute;

import cn.xinqing.diary.admin.dto.UpdateUserStatusDTO;

import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 管理员控制层
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    /**
     * 查询管理员后台统计概览
     */
    @GetMapping("/dashboard")
    public ResponseEntity<Result<AdminDashboardVO>> getDashboard() {

        // 查询系统统计数据
        AdminDashboardVO result =
                adminService.getDashboard();

        // 返回统一响应结果
        return ResponseEntity.ok(Result.success(result));
    }

    /**
     * 管理员分页查询用户列表
     */
    @GetMapping("/users")
    public ResponseEntity<Result<PageVO<AdminUserVO>>> getUserPage(
            @Valid @ModelAttribute AdminUserQueryDTO query
    ) {

        // 查询符合条件的普通用户
        PageVO<AdminUserVO> result =
                adminService.getUserPage(query);

        // 返回统一分页结果
        return ResponseEntity.ok(
                Result.success(result)
        );
    }



    /**
     * 禁用或启用普通用户
     */
    @PutMapping("/users/{id}/status")
    public ResponseEntity<Result<Void>> updateUserStatus(
            @PathVariable("id") Long userId,
            @Valid @RequestBody UpdateUserStatusDTO dto
    ) {

        // 校验用户ID
        if (userId <= 0) {
            return ResponseEntity.badRequest()
                    .body(Result.error(400, "用户ID不正确"));
        }

        // 调用业务层修改用户状态
        AdminService.StatusResult result =
                adminService.updateUserStatus(userId, dto);

        // 根据业务处理结果返回响应
        return switch (result) {

            case SUCCESS ->
                    ResponseEntity.ok(Result.success());

            case USER_NOT_FOUND ->
                    ResponseEntity.status(404)
                            .body(Result.error(
                                    404,
                                    "普通用户不存在"
                            ));

            case CONFLICT ->
                    ResponseEntity.status(409)
                            .body(Result.error(
                                    409,
                                    "用户状态已发生变化，请刷新后重试"
                            ));
        };
    }

}