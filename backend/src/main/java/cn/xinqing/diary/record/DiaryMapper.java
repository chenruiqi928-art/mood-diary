package cn.xinqing.diary.record;

import cn.xinqing.diary.record.dto.DiaryQueryDTO;
import cn.xinqing.diary.record.vo.DiaryListVO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

import cn.xinqing.diary.record.vo.DiaryDetailVO;

import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Delete;

/**
 * 日记数据访问层
 */
@Mapper
public interface DiaryMapper extends BaseMapper<Diary> {

    /**
     * 分页查询当前用户的日记
     * 支持关键词、日期和心情筛选
     */
    @Select("""
            <script>
            SELECT
                d.id,
                d.title,
                LEFT(d.content, 100) AS contentPreview,
                d.mood_type AS moodType,
                d.mood_score AS moodScore,
                d.record_type AS recordType,
                d.is_favorite AS favorite,
                d.record_time AS recordTime,

                EXISTS (
                    SELECT 1
                    FROM ai_analysis a
                    WHERE a.diary_id = d.id
                ) AS analyzed

            FROM diary d

            WHERE d.user_id = #{userId}

            <if test="query.favoriteOnly == true">
                AND d.is_favorite = 1
            </if>

            <if test="query.keyword != null
                      and query.keyword != ''">

                AND (
                    LOCATE(#{query.keyword}, d.title) > 0
                    OR
                    LOCATE(#{query.keyword}, d.content) > 0
                )

            </if>

            <if test="query.moodType != null
                      and query.moodType != ''">

                AND d.mood_type = #{query.moodType}

            </if>

            <if test="startTime != null">

                AND d.record_time >= #{startTime}

            </if>

            <if test="endTime != null">

                AND d.record_time &lt; #{endTime}

            </if>

            ORDER BY d.record_time DESC, d.id DESC

            </script>
            """)
    Page<DiaryListVO> selectDiaryPage(

            Page<DiaryListVO> page,

            @Param("userId") Long userId,

            @Param("query") DiaryQueryDTO query,

            @Param("startTime") LocalDateTime startTime,

            @Param("endTime") LocalDateTime endTime
    );

        /**
         * 根据日记ID查询当前用户的日记详情
         * 同时限制用户ID，防止跨账号访问
         */
        @Select("""
                SELECT
                    d.id,
                    d.title,
                    d.content,
                    d.mood_type AS moodType,
                    d.mood_score AS moodScore,
                    d.record_type AS recordType,
                    d.is_favorite AS favorite,
                    d.record_time AS recordTime,
                    d.update_time AS updateTime,

                    EXISTS (
                        SELECT 1
                        FROM ai_analysis a
                        WHERE a.diary_id = d.id
                    ) AS analyzed

                FROM diary d

                WHERE d.id = #{diaryId}
                AND d.user_id = #{userId}
                """)
        DiaryDetailVO selectDiaryDetail(

                @Param("diaryId") Long diaryId,

                @Param("userId") Long userId
        );


        /**
     * 编辑前查询并锁定当前用户的日记
     * 防止同一条记录被并发修改
     */
    @Select("""
            SELECT
                id,
                user_id AS userId,
                title,
                content,
                mood_type AS moodType,
                mood_score AS moodScore,
                record_type AS recordType,
                record_time AS recordTime,
                update_time AS updateTime
            FROM diary
            WHERE id = #{diaryId}
            AND user_id = #{userId}
            FOR UPDATE
            """)
    Diary selectForUpdate(

            @Param("diaryId") Long diaryId,

            @Param("userId") Long userId
    );


    /**
     * 更新当前用户的日记
     * 保留原始记录时间和创建时间
     */
    @Update("""
            UPDATE diary
            SET
                title = #{title},
                content = #{content},
                mood_type = #{moodType},
                mood_score = #{moodScore},
                record_type = #{recordType},
                update_time = CURRENT_TIMESTAMP(6)
            WHERE id = #{id}
            AND user_id = #{userId}
            """)
    int updateDiary(Diary diary);


    /**
     * 清除当前用户指定日记的旧AI分析结果
     * 正文发生变化时调用
     */
    @Delete("""
            DELETE a
            FROM ai_analysis a
            INNER JOIN diary d
                ON a.diary_id = d.id
            WHERE d.id = #{diaryId}
            AND d.user_id = #{userId}
            """)
    int deleteAnalysisByDiaryId(

            @Param("diaryId") Long diaryId,

            @Param("userId") Long userId
    );


    /**
     * 删除当前用户指定的日记
     * 数据库通过外键级联删除标签关联和AI分析
     */
    @Delete("""
            DELETE FROM diary
            WHERE id = #{diaryId}
            AND user_id = #{userId}
            """)
    int deleteDiary(

            @Param("diaryId") Long diaryId,

            @Param("userId") Long userId
    );


    /**
     * 修改当前用户的日记收藏状态
     * 收藏操作不改变日记正文的修改时间
     */
    @Update("""
            UPDATE diary
            SET is_favorite = #{favorite},
                update_time = update_time
            WHERE id = #{diaryId}
            AND user_id = #{userId}
            """)
    int updateFavorite(
            @Param("diaryId") Long diaryId,
            @Param("userId") Long userId,
            @Param("favorite") Boolean favorite
    );


}