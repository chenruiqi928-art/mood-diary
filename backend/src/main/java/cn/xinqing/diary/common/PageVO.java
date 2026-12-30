package cn.xinqing.diary.common;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用分页返回对象
 * T 表示当前分页中的数据类型
 */
@Getter
@AllArgsConstructor
public class PageVO<T> {

    // 数据总条数
    private long total;

    // 当前页码
    private long page;

    // 每页显示数量
    private long pageSize;

    // 当前页的数据列表
    private List<T> records;
}
