package cn.xinqing.diary.ai;

import lombok.Getter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 大语言模型配置类
 * 统一管理模型地址、密钥和超时时间
 */
@Getter
@Component
public class AiProperties {

    // 模型API基础地址
    @Value("${ai.base-url}")
    private String baseUrl;

    // 模型API密钥
    @Value("${ai.api-key}")
    private String apiKey;

    // 模型名称
    @Value("${ai.model}")
    private String model;

    // 建立连接的超时时间
    @Value("${ai.connect-timeout}")
    private int connectTimeout;

    // 等待模型响应的超时时间
    @Value("${ai.read-timeout}")
    private int readTimeout;

    /**
     * 判断AI服务是否已经配置
     */
    public boolean isConfigured() {

        return !baseUrl.isBlank()
                && !apiKey.isBlank()
                && !model.isBlank();
    }
}