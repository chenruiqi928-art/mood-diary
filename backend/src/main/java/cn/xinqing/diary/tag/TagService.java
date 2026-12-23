package cn.xinqing.diary.tag;

import java.util.List;
import org.springframework.stereotype.Service;

/** 管理记录页可选的因素。 */
@Service
public class TagService {
    private final TagMapper mapper;

    public TagService(TagMapper mapper) {
        this.mapper = mapper;
    }

    /** 空表返回空列表，保留与数据库故障的区别。 */
    public List<TagVO> list() {
        return mapper.findAll();
    }
}
