package cn.xinqing.diary.record;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import cn.xinqing.diary.record.vo.DiaryTagVO;
import org.apache.ibatis.annotations.Select;
import java.util.List;

/**
 * 日记标签关联数据访问层
 * 联合主键表使用自定义SQL操作
 */
@Mapper
public interface DiaryTagMapper {

    /**
     * 新增日记与标签的关联
     */
    @Insert("""
            INSERT INTO diary_tag (diary_id, tag_id)
            VALUES (#{diaryId}, #{tagId})
            """)
    int insert(DiaryTag diaryTag);

    /**
     * 编辑日记时清除原有标签关联
     * 不删除公共标签
     */
    @Delete("""
            DELETE FROM diary_tag
            WHERE diary_id = #{diaryId}
            """)
    int deleteByDiaryId(
            @Param("diaryId") Long diaryId
    );
    /**
     * 批量查询当前用户多篇日记关联的标签
     * 避免逐篇查询产生N+1问题
     */
    @Select("""
            <script>
            SELECT
                dt.diary_id AS diaryId,
                mt.id AS tagId,
                mt.tag_name AS tagName
            FROM diary_tag dt
            INNER JOIN mood_tag mt
                ON dt.tag_id = mt.id
            INNER JOIN diary d
                ON dt.diary_id = d.id
            WHERE d.user_id = #{userId}

            <choose>
                <when test="diaryIds != null and diaryIds.size() > 0">
                    AND dt.diary_id IN
                    <foreach collection="diaryIds"
                             item="id"
                             open="("
                             separator=","
                             close=")">
                        #{id}
                    </foreach>
                </when>
                <otherwise>
                    AND 1 = 0
                </otherwise>
            </choose>

            ORDER BY dt.diary_id, mt.sort_order, mt.id
            </script>
            """)
    List<DiaryTagVO> findByDiaryIds(
            @Param("userId") Long userId,
            @Param("diaryIds") List<Long> diaryIds
    );
    
}

