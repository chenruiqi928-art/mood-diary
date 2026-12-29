package cn.xinqing.diary.ai;

import cn.xinqing.diary.ai.vo.AiAnalysisVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

import cn.xinqing.diary.ai.vo.WeeklyReportVO;

import cn.xinqing.diary.ai.vo.MoodInsightVO;

/**
 * AI 分析结果解析器
 * 负责将模型返回的 JSON 转换为 Java 对象
 */
@Component
@RequiredArgsConstructor
public class AiResultParser {

    private final ObjectMapper objectMapper;

    /**
     * 解析单篇日记分析结果
     */
    public AiAnalysisVO parse(String content) {

        if (content == null || content.isBlank()) {
            throw new IllegalStateException("AI 返回内容为空");
        }

        try {
            // 将 JSON 字符串转换为树形结构
            JsonNode root = objectMapper.readTree(content);

            if (root == null || !root.isObject()) {
                throw new IllegalStateException("AI 返回格式错误");
            }

            // 创建分析结果对象
            AiAnalysisVO result = new AiAnalysisVO();

            // 提取并校验各个字段
            result.setEmotions(readList(root, "emotions", 1, 3));
            result.setReason(readText(root, "reason"));
            result.setComfort(readText(root, "comfort"));
            result.setSuggestions(readList(root, "suggestions", 2, 3));

            return result;

        } catch (JacksonException e) {
            throw new IllegalStateException("AI 返回的 JSON 格式错误");
        }
    }
    /**
     * 解析AI情绪周报结果
     */
    public WeeklyReportVO parseWeeklyReport(String content) {

        // 检查模型返回内容是否为空
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("AI 周报内容为空");
        }

        try {
            // 将JSON字符串转换为树形结构
            JsonNode root = objectMapper.readTree(content);

            // 检查根节点是否为JSON对象
            if (root == null || !root.isObject()) {
                throw new IllegalStateException("AI 周报格式错误");
            }

            // 创建周报返回对象
            WeeklyReportVO result = new WeeklyReportVO();

            // 读取并校验周报总结
            result.setSummary(
                    readText(root, "summary")
            );

            // 读取并校验行动建议，限制为2到3条
            result.setSuggestions(
                    readList(root, "suggestions", 2, 3)
            );

            return result;

        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "AI 周报JSON格式错误"
            );
        }
    }

    /**
     * 解析AI情绪规律洞察结果
     */
    public MoodInsightVO parseMoodInsight(String content) {

        if (content == null || content.isBlank()) {
            throw new IllegalStateException("AI洞察内容为空");
        }

        try {
            // 将模型返回的JSON转换为树形结构
            JsonNode root = objectMapper.readTree(content);

            if (root == null || !root.isObject()) {
                throw new IllegalStateException("AI洞察格式错误");
            }

            MoodInsightVO result = new MoodInsightVO();

            // 读取整体情绪总结
            result.setSummary(
                    readText(root, "summary")
            );

            // 情绪规律限制为1至3条
            result.setPatterns(
                    readList(root, "patterns", 1, 3)
            );

            // 行动建议限制为2至3条
            result.setSuggestions(
                    readList(root, "suggestions", 2, 3)
            );

            return result;

        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "AI洞察JSON格式错误"
            );
        }
    }

    /**
     * 读取并校验字符串字段
     */
    private String readText(JsonNode root, String field) {

        JsonNode node = root.path(field);

        // 必须是非空字符串
        if (!node.isString() || node.stringValue().isBlank()) {
            throw new IllegalStateException("AI 返回的文本字段异常");
        }

        return node.stringValue().strip();
    }

    /**
     * 读取并校验字符串数组
     *
     * @param root JSON 根节点
     * @param field 字段名称
     * @param min 最少元素数量
     * @param max 最多元素数量
     */
    private List<String> readList(JsonNode root, String field,
                                int min, int max) {

        JsonNode node = root.path(field);

        // 判断是否为数组，并检查元素数量
        if (!node.isArray() || node.size() < min || node.size() > max) {
            throw new IllegalStateException("AI 返回的数组格式异常");
        }

        List<String> list = new ArrayList<>();

        // 逐个检查数组中的元素
        for (JsonNode item : node) {

            if (!item.isString() || item.stringValue().isBlank()) {
                throw new IllegalStateException("AI 返回的数组内容异常");
            }

            list.add(item.stringValue().strip());
        }

        return list;
    }


}