package cn.xinqing.diary.admin;

import cn.xinqing.diary.admin.vo.AdminDashboardVO;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import cn.xinqing.diary.admin.dto.AdminUserQueryDTO;
import cn.xinqing.diary.admin.vo.AdminUserVO;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 管理员数据访问层
 */
@Mapper
public interface AdminMapper {

    /**
     * 查询系统统计概览
     * 不读取用户日记正文
     */
    @Select("""
            SELECT

                (SELECT COUNT(*)
                 FROM sys_user
                 WHERE role = 'USER') AS userCount,

                (SELECT COUNT(*)
                 FROM diary) AS diaryCount

            """)
    AdminDashboardVO selectDashboard();



    /**
     * 分页查询普通用户
     * 支持用户名模糊搜索及账号状态筛选
     */
    @Select("""
            <script>

            SELECT
                id,
                username,
                nickname,
                status,
                create_time AS createTime

            FROM sys_user

            WHERE role = 'USER'

            <if test="query.keyword != null
                      and query.keyword != ''">

                AND LOCATE(#{query.keyword}, username) > 0

            </if>

            <if test="query.status != null">

                AND status = #{query.status}

            </if>

            ORDER BY create_time DESC, id DESC

            </script>
            """)
    Page<AdminUserVO> selectUserPage(
            Page<AdminUserVO> page,
            @Param("query") AdminUserQueryDTO query
    );




    /**
     * 查询普通用户当前状态
     * 排除管理员账号
     */
    @Select("""
            SELECT status
            FROM sys_user
            WHERE id = #{userId}
            AND role = 'USER'
            """)
    Integer selectUserStatus(
            @Param("userId") Long userId
    );

    /**
     * 修改普通用户状态
     * 状态发生变化时同步更新JWT凭证版本
     */
    @Update("""
            UPDATE sys_user

            SET status = #{status},

                update_time = GREATEST(
                    CURRENT_TIMESTAMP(6),
                    TIMESTAMPADD(MICROSECOND, 1, update_time)
                )

            WHERE id = #{userId}
            AND role = 'USER'
            AND status != #{status}
            """)
    int updateUserStatus(
            @Param("userId") Long userId,
            @Param("status") Integer status
    );


}