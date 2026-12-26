package cn.xinqing.diary.ai;

import lombok.RequiredArgsConstructor;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

/**
 * 大语言模型客户端
 * 负责与 DeepSeek API 通信
 */
@Component
@RequiredArgsConstructor
public class AiClient {

    private final AiProperties aiProperties;

    // 仅允许使用 Flash 模型
    private static final String MODEL = "deepseek-flash";

    /**
     * 创建 HTTP 请求客户端
     */
    private RestClient createClient() {

        // 检查 AI 配置是否完整
        if (!aiProperties.isConfigured()) {
            throw new IllegalStateException("AI 服务尚未配置");
        }

        // 防止误用其他模型
        if (!MODEL.equals(aiProperties.getModel())) {
            throw new IllegalStateException("仅支持 Flash 模型");
        }

        // 创建请求工厂
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        // 设置连接超时和读取超时
        factory.setConnectTimeout(aiProperties.getConnectTimeout());
        factory.setReadTimeout(aiProperties.getReadTimeout());

        // 构建 HTTP 客户端
        return RestClient.builder()
                .baseUrl(aiProperties.getBaseUrl())
                .requestFactory(factory)
                .build();
    }

    /**
     * 调用大语言模型
     *
     * @param systemPrompt 系统提示词
     * @param content 待分析的内容
     * @return AI 返回的 JSON 字符串
     */
    public String chat(String systemPrompt, String content) {

        RestClient client = createClient();

        // 构建请求体
        Map<String, Object> requestBody = Map.of(
                "model", MODEL,
                "stream", false,
                "thinking", Map.of("type", "disabled"),
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of(
                                "role", "system",
                                "content", systemPrompt
                        ),
                        Map.of(
                                "role", "user",
                                "content", content
                        )
                )
        );

        try {
            // 向 DeepSeek 发送 POST 请求
            JsonNode response = client.post()
                    .uri("/chat/completions")
                    .headers(headers ->
                            headers.setBearerAuth(aiProperties.getApiKey()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            // 检查响应是否为空
            if (response == null) {
                throw new IllegalStateException("AI 未返回结果");
            }

            // 获取第一条模型回复
            JsonNode choice = response.path("choices").path(0);

            // 检查模型是否正常完成回答
            if (!"stop".equals(choice.path("finish_reason").asString(""))) {
                throw new IllegalStateException("AI 分析未正常完成");
            }

            // 提取 AI 回复内容
            String result = choice.path("message")
                    .path("content")
                    .stringValue("");

            // 防止返回空内容
            if (result.isBlank()) {
                throw new IllegalStateException("AI 返回内容为空");
            }

            return result;

        } catch (RestClientException e) {
            // 避免将密钥、日记及模型原始响应暴露给前端
            throw new IllegalStateException("AI 服务调用失败，请稍后重试");
        }
    }
}