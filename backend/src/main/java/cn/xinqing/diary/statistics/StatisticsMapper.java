package cn.xinqing.diary.statistics;

import cn.xinqing.diary.statistics.vo.CalendarDayVO;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

import cn.xinqing.diary.statistics.vo.OverviewVO;

import cn.xinqing.diary.statistics.vo.TrendVO;
import cn.xinqing.diary.statistics.vo.MoodDistributionVO;

import cn.xinqing.diary.statistics.vo.FactorStatisticsVO;
import cn.xinqing.diary.statistics.vo.WeeklyStatisticsVO;

import java.time.LocalDate;

import cn.xinqing.diary.statistics.vo.DayTypeStatisticsVO;

import cn.xinqing.diary.statistics.vo.TagInsightVO;

/**
 * 情绪统计数据访问层
 */
@Mapper
public interface StatisticsMapper {

    /**
     * 查询指定时间范围内的每日心情统计
     */
    @Select("""
            WITH daily_data AS (
                SELECT
                    id,
                    DATE(record_time) AS record_date,
                    record_time,
                    mood_type,

                    COUNT(*) OVER (
                        PARTITION BY DATE(record_time)
                    ) AS record_count,

                    AVG(mood_score) OVER (
                        PARTITION BY DATE(record_time)
                    ) AS average_score,

                    COUNT(*) OVER (
                        PARTITION BY DATE(record_time), mood_type
                    ) AS mood_count

                FROM diary
                WHERE user_id = #{userId}
                AND record_time >= #{startTime}
                AND record_time < #{endTime}
            ),

            ranked_data AS (
                SELECT
                    record_date,
                    record_count,
                    average_score,
                    mood_type,

                    ROW_NUMBER() OVER (
                        PARTITION BY record_date
                        ORDER BY mood_count DESC,
                                 record_time DESC,
                                 id DESC
                    ) AS rn

                FROM daily_data
            )

            SELECT
                record_date AS date,
                record_count AS recordCount,
                average_score AS averageScore,
                mood_type AS moodType

            FROM ranked_data
            WHERE rn = 1
            ORDER BY record_date ASC
            """)
    List<CalendarDayVO> selectCalendar(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );


    /**
     * 查询首页统计概览
     * 统计累计记录次数和本月平均评分
     */
    @Select("""
            SELECT
                COUNT(*) AS totalCount,

                AVG(
                    CASE
                        WHEN record_time >= #{startTime}
                        AND record_time < #{endTime}
                        THEN mood_score
                    END
                ) AS monthAverage

            FROM diary

            WHERE user_id = #{userId}
            """)
    OverviewVO selectOverview(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );



    /**
     * 查询指定时间范围内每天的平均心情评分
     */
    @Select("""
            SELECT
                DATE(record_time) AS date,
                AVG(mood_score) AS averageScore

            FROM diary

            WHERE user_id = #{userId}
            AND record_time >= #{startTime}
            AND record_time < #{endTime}

            GROUP BY DATE(record_time)

            ORDER BY DATE(record_time) ASC
            """)
    List<TrendVO> selectTrend(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    /**
     * 统计指定时间范围内各种心情的出现次数
     */
    @Select("""
            SELECT
                mood_type AS moodType,
                COUNT(*) AS recordCount

            FROM diary

            WHERE user_id = #{userId}
            AND record_time >= #{startTime}
            AND record_time < #{endTime}

            GROUP BY mood_type

            ORDER BY recordCount DESC, mood_type ASC
            """)
    List<MoodDistributionVO> selectMoodDistribution(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    /**
     * 统计指定时间范围内各影响因素的出现次数和平均评分
     */
    @Select("""
            SELECT
                t.id AS tagId,
                t.tag_name AS tagName,
                COUNT(*) AS recordCount,
                AVG(d.mood_score) AS averageScore

            FROM diary d

            INNER JOIN diary_tag dt
                ON d.id = dt.diary_id

            INNER JOIN mood_tag t
                ON dt.tag_id = t.id

            WHERE d.user_id = #{userId}
            AND d.record_time >= #{startTime}
            AND d.record_time < #{endTime}

            GROUP BY t.id, t.tag_name, t.sort_order

            ORDER BY recordCount DESC,
                    t.sort_order ASC,
                    t.id ASC
            """)
    List<FactorStatisticsVO> selectFactorStatistics(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    /**
     * 查询本周情绪统计数据
     * 同一天多次记录只计为一个记录日
     */
    @Select("""
            SELECT
                COUNT(*) AS recordCount,

                COUNT(DISTINCT DATE(record_time)) AS recordDays,

                AVG(mood_score) AS averageScore,

                MAX(mood_score) AS maxScore,

                MIN(mood_score) AS minScore

            FROM diary

            WHERE user_id = #{userId}
            AND record_time >= #{startTime}
            AND record_time < #{endTime}
            """)
    WeeklyStatisticsVO selectWeeklyStatistics(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );



    /**
     * 查询用户所有有记录的日期
     * 同一天多次记录只保留一个日期
     * 按日期升序排列，便于计算连续记录天数
     */
    @Select("""
            SELECT DISTINCT DATE(record_time) AS recordDate
            FROM diary
            WHERE user_id = #{userId}
            AND record_time < #{endTime}
            ORDER BY recordDate ASC
            """)
    List<LocalDate> selectRecordDates(
            @Param("userId") Long userId,
            @Param("endTime") LocalDateTime endTime
    );


    /**
     * 分别统计工作日和周末的情绪数据
     * 按自然星期划分，不考虑法定节假日及调休
     */
    @Select("""
            SELECT
                CASE
                    WHEN WEEKDAY(record_time) IN (5, 6)
                        THEN 'WEEKEND'
                    ELSE 'WEEKDAY'
                END AS dayType,

                COUNT(*) AS recordCount,

                COUNT(DISTINCT DATE(record_time)) AS recordDays,

                AVG(mood_score) AS averageScore

            FROM diary

            WHERE user_id = #{userId}
            AND record_time >= #{startTime}
            AND record_time < #{endTime}

            GROUP BY dayType
            """)
    List<DayTypeStatisticsVO> selectDayTypeStatistics(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );



    /**
     * 统计不同标签与心情评分之间的关联
     * 每个标签分别比较选中组和未选中组
     */
    @Select("""
            SELECT
                t.tag_name AS tagName,

                COUNT(dt.tag_id) AS taggedCount,

                COUNT(*) - COUNT(dt.tag_id) AS untaggedCount,

                COUNT(DISTINCT CASE
                    WHEN dt.tag_id IS NOT NULL
                    THEN DATE(d.record_time)
                END) AS taggedDays,

                COUNT(DISTINCT CASE
                    WHEN dt.tag_id IS NULL
                    THEN DATE(d.record_time)
                END) AS untaggedDays,

                AVG(CASE
                    WHEN dt.tag_id IS NOT NULL
                    THEN d.mood_score
                END) AS taggedAverage,

                AVG(CASE
                    WHEN dt.tag_id IS NULL
                    THEN d.mood_score
                END) AS untaggedAverage

            FROM diary d

            CROSS JOIN mood_tag t

            LEFT JOIN diary_tag dt
                ON dt.diary_id = d.id
                AND dt.tag_id = t.id

            WHERE d.user_id = #{userId}
            AND d.record_time >= #{startTime}
            AND d.record_time < #{endTime}

            GROUP BY t.id, t.tag_name

            HAVING COUNT(dt.tag_id) > 0
            AND COUNT(dt.tag_id) < COUNT(*)

            ORDER BY taggedCount DESC, t.id ASC
            """)
    List<TagInsightVO> selectTagInsights(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}
