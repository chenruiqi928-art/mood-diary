package cn.xinqing.diary.tag;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 对外提供公共标签查询。 */
@RestController
public class TagController {
    private final TagService service;

    /** 由 Spring 注入公共标签服务，快速记录与完整日记共用这一份列表。 */
    public TagController(TagService service) {
        this.service = service;
    }

    /** 返回按显示顺序排列的标签。 */
    @GetMapping("/api/tags")
    public List<TagVO> list() {
        return service.list();
    }
}
