package cn.xinqing.diary.admin;

import cn.xinqing.diary.admin.vo.AdminDashboardVO;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import cn.xinqing.diary.admin.dto.AdminUserQueryDTO;
import cn.xinqing.diary.admin.vo.AdminUserVO;
import cn.xinqing.diary.common.PageVO;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import cn.xinqing.diary.admin.dto.UpdateUserStatusDTO;

/**
 * 管理员业务层
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminMapper adminMapper;

    /**
     * 获取系统统计概览
     */
    public AdminDashboardVO getDashboard() {

        // 查询普通用户总数和心情记录总数
        return adminMapper.selectDashboard();
    }




    /**
     * 分页查询普通用户
     * 支持用户名搜索和账号状态筛选
     */
    public PageVO<AdminUserVO> getUserPage(
            AdminUserQueryDTO query
    ) {

        // 去除搜索关键词首尾空白
        if (query.getKeyword() != null) {
            query.setKeyword(query.getKeyword().strip());
        }

        // 创建MyBatis-Plus分页对象
        Page<AdminUserVO> page = new Page<>(
                query.getPage(),
                query.getPageSize()
        );

        // 执行分页查询
        Page<AdminUserVO> result =
                adminMapper.selectUserPage(page, query);

        // 转换为项目统一的分页返回对象
        return new PageVO<>(
                result.getTotal(),
                result.getCurrent(),
                result.getSize(),
                result.getRecords()
        );
    }


    /**
     * 用户状态修改结果
     */
    public enum StatusResult {

        SUCCESS,

        USER_NOT_FOUND,

        CONFLICT
    }

    /**
     * 禁用或启用普通用户
     */
    public StatusResult updateUserStatus(
            Long userId,
            UpdateUserStatusDTO dto
    ) {

        // 获取目标状态
        Integer targetStatus = dto.getStatus();

        // 执行状态更新
        int rows = adminMapper.updateUserStatus(
                userId,
                targetStatus
        );

        // 更新成功
        if (rows == 1) {
            return StatusResult.SUCCESS;
        }

        // 未更新时查询当前状态
        Integer currentStatus =
                adminMapper.selectUserStatus(userId);

        // 用户不存在或目标账号为管理员
        if (currentStatus == null) {
            return StatusResult.USER_NOT_FOUND;
        }

        // 当前状态已经符合要求
        if (currentStatus.equals(targetStatus)) {
            return StatusResult.SUCCESS;
        }

        // 状态被其他请求修改
        return StatusResult.CONFLICT;
    }


}