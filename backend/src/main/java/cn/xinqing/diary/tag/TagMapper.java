package cn.xinqing.diary.tag;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 读取所有用户共用的因素标签。 */
@Mapper
public interface TagMapper {
    /** 排序值相同时按编号固定展示顺序。 */
    @Select("SELECT id, tag_name AS tagName FROM mood_tag ORDER BY sort_order, id")
    List<TagVO> findAll();
}
