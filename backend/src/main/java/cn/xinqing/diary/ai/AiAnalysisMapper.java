package cn.xinqing.diary.ai;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

/**
 * AI 分析结果数据访问层
 */
@Mapper
public interface AiAnalysisMapper {

    /**
     * 查询当前用户指定日记的分析结果
     */
    @Select("""
            SELECT
                a.id,
                a.diary_id AS diaryId,
                a.emotions,
                a.reason,
                a.comfort,
                a.suggestions,
                a.create_time AS createTime,
                a.update_time AS updateTime
            FROM ai_analysis a
            INNER JOIN diary d
                ON a.diary_id = d.id
            WHERE d.id = #{diaryId}
            AND d.user_id = #{userId}
            """)
    AiAnalysis selectByDiaryId(
            @Param("diaryId") Long diaryId,
            @Param("userId") Long userId
    );

    /**
     * 保存或更新分析结果
     * 仅允许写入当前用户未发生变化的完整日记
     */
    @Insert("""
            INSERT INTO ai_analysis
                (diary_id, emotions, reason, comfort, suggestions)
            SELECT
                d.id,
                #{analysis.emotions},
                #{analysis.reason},
                #{analysis.comfort},
                #{analysis.suggestions}
            FROM diary d
            WHERE d.id = #{analysis.diaryId}
            AND d.user_id = #{userId}
            AND d.record_type = 1
            AND d.update_time = #{updateTime}
            ON DUPLICATE KEY UPDATE
                emotions = #{analysis.emotions},
                reason = #{analysis.reason},
                comfort = #{analysis.comfort},
                suggestions = #{analysis.suggestions},
                update_time = CURRENT_TIMESTAMP(6)
            """)
    int saveOrUpdate(
            @Param("analysis") AiAnalysis analysis,
            @Param("userId") Long userId,
            @Param("updateTime") LocalDateTime updateTime
    );
}