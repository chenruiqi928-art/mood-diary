package cn.xinqing.diary.record;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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
}