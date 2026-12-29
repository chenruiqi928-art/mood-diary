package cn.xinqing.diary.ai;

import cn.xinqing.diary.ai.vo.MoodInsightVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI情绪规律洞察生成器
 * 负责获取统计数据、调用大模型及解析结果
 */
@Service
@RequiredArgsConstructor
public class MoodInsightGenerator {

    private final MoodInsightService moodInsightService;

    private final AiClient aiClient;

    private final AiResultParser aiResultParser;

    private final ObjectMapper objectMapper;

    // 防止同一用户重复提交生成请求
    private final Set<Long> generatingUsers =
            ConcurrentHashMap.newKeySet();

    /**
     * 生成近30天情绪规律洞察
     */
    public MoodInsightVO generate(Long userId) {

        // 限制同一用户并发生成
        if (!generatingUsers.add(userId)) {
            throw new AiAnalysisException(
                    409,
                    "情绪洞察正在生成中，请稍后再试"
            );
        }

        try {
            // 查询近30天统计数据
            MoodInsightService.InsightData data =
                    moodInsightService.getInsightData(userId);

            // 将汇总数据转换为JSON
            String content = buildContent(data);

            // 在数据库查询事务结束后调用AI
            String response = aiClient.chat(
                    AiPrompt.MOOD_INSIGHT,
                    content
            );

            // 解析并校验模型返回结果
            return aiResultParser.parseMoodInsight(response);

        } finally {
            // 无论成功还是失败，都解除生成限制
            generatingUsers.remove(userId);
        }
    }

    /**
     * 构建发送给AI的统计数据
     * 不包含用户身份信息及日记正文
     */
    private String buildContent(
            MoodInsightService.InsightData data) {

        try {
            return objectMapper.writeValueAsString(data);

        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "情绪洞察统计数据转换失败"
            );
        }
    }
}