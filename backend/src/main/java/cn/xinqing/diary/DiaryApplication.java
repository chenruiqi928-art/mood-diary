package cn.xinqing.diary;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 心晴日记后端入口。 */
@SpringBootApplication
public class DiaryApplication {
    /** 启动内嵌 Web 服务并扫描业务组件。 */
    public static void main(String[] args) {
        SpringApplication.run(DiaryApplication.class, args);
    }
}
