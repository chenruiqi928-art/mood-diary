package cn.xinqing.diary.record;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 日记数据访问层
 */
@Mapper
public interface DiaryMapper extends BaseMapper<Diary> {

}