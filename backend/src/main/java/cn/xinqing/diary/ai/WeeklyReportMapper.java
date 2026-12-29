package cn.xinqing.diary.ai;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;

import cn.xinqing.diary.ai.vo.WeeklyReportListVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import org.apache.ibatis.annotations.Delete;

/**
 * AI 情绪周报数据库操作
 */
@Mapper
public interface WeeklyReportMapper {

    /**
     * 保存周报。
     * 同一用户同一周重新生成时，更新原有周报。
     */
    @Insert("""
        INSERT INTO weekly_report (
            user_id,
            week_start,
            week_end,
            statistics_end_time,
            record_count,
            record_days,
            avg_score,
            summary,
            suggestions
        )
        VALUES (
            #{userId},
            #{weekStart},
            #{weekEnd},
            #{statisticsEndTime},
            #{recordCount},
            #{recordDays},
            #{avgScore},
            #{summary},
            #{suggestions}
        )
        ON DUPLICATE KEY UPDATE
            week_end = #{weekEnd},
            statistics_end_time = #{statisticsEndTime},
            record_count = #{recordCount},
            record_days = #{recordDays},
            avg_score = #{avgScore},
            summary = #{summary},
            suggestions = #{suggestions},
            update_time = CURRENT_TIMESTAMP(6)
        """)
    int saveOrUpdate(WeeklyReport report);

    /**
     * 查询指定用户某一周的周报。
     * 通过用户ID限制数据访问范围。
     */
    @Select("""
        SELECT
            id,
            user_id AS userId,
            week_start AS weekStart,
            week_end AS weekEnd,
            statistics_end_time AS statisticsEndTime,
            record_count AS recordCount,
            record_days AS recordDays,
            avg_score AS avgScore,
            summary,
            suggestions,
            create_time AS createTime,
            update_time AS updateTime
        FROM weekly_report
        WHERE user_id = #{userId}
          AND week_start = #{weekStart}
        """)
    WeeklyReport selectByWeek(
            @Param("userId") Long userId,
            @Param("weekStart") LocalDate weekStart
    );



    /**
     * 分页查询当前用户保存的周报。
     * 按周开始日期倒序排列，最新周报优先显示。
     */
    @Select("""
        SELECT
            id,
            week_start AS weekStart,
            week_end AS weekEnd,
            statistics_end_time AS statisticsEndTime,
            record_count AS recordCount,
            record_days AS recordDays,
            avg_score AS avgScore,
            summary,
            update_time AS updateTime
        FROM weekly_report
        WHERE user_id = #{userId}
        ORDER BY week_start DESC
        """)
    Page<WeeklyReportListVO> selectHistoryPage(
            Page<WeeklyReportListVO> page,
            @Param("userId") Long userId
    );

    /**
     * 查询指定用户的周报详情
     * 同时校验周报ID和用户ID，防止越权访问
     */
    @Select("""
        SELECT
            id,
            user_id AS userId,
            week_start AS weekStart,
            week_end AS weekEnd,
            statistics_end_time AS statisticsEndTime,
            record_count AS recordCount,
            record_days AS recordDays,
            avg_score AS avgScore,
            summary,
            suggestions,
            create_time AS createTime,
            update_time AS updateTime
        FROM weekly_report
        WHERE id = #{id}
        AND user_id = #{userId}
        """)
    WeeklyReport selectByIdAndUserId(
            @Param("id") Long id,
            @Param("userId") Long userId
    );

    /**
     * 删除当前用户自己的周报
     * 返回实际删除的记录数量
     */
    @Delete("""
        DELETE FROM weekly_report
        WHERE id = #{id}
        AND user_id = #{userId}
        """)
    int deleteByIdAndUserId(
            @Param("id") Long id,
            @Param("userId") Long userId
    );
}