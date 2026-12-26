package cn.xinqing.diary.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置类
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 分页拦截器
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {

        // 创建 MyBatis-Plus 拦截器
        MybatisPlusInterceptor interceptor =
                new MybatisPlusInterceptor();

        // 创建 MySQL 分页插件
        PaginationInnerInterceptor pagination =
                new PaginationInnerInterceptor(DbType.MYSQL);

        // 限制单页最大查询数量
        pagination.setMaxLimit(100L);

        // 超出最大页码时返回空列表
        pagination.setOverflow(false);

        // 添加分页插件
        interceptor.addInnerInterceptor(pagination);

        return interceptor;
    }
}