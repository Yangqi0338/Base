package com.newzkl.platform.base.biz.ai.domain.product;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.agent.support.LlmJsonSupport;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 商品 AI 能力领域
 *
 * <p>当前提供标题生成：组装多模态提示词调用 AI，单次生成 3 条互不重复的商品标题</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiProductDomain {

    private final AiChatGateway chatGateway;

    /**
     * 根据商品图片生成标题
     *
     * @param imageUrls  商品图片链接（非空）
     * @param userPrompt 用户补充要求（可为空）
     * @return 3 条互不重复的标题
     */
    public List<String> generateTitles(List<String> imageUrls, String userPrompt) {
        List<AiChatMessage> messages = List.of(
                new AiChatMessage(AiChatRole.SYSTEM, AiProductPrompts.titleSystemPrompt()),
                new AiChatMessage(AiChatRole.USER, AiProductPrompts.buildTitleUserPrompt(imageUrls.size(), userPrompt)));

        AiChatChunk chunk;
        try {
            chunk = chatGateway.complete(AiChatRequest.withImages(messages, imageUrls));
        } catch (Exception e) {
            log.error("商品标题生成调用失败", e);
            throw new BusinessException(BaseErrorCode.OPERATE_FAIL.getCode(), "标题生成失败，请稍后重试");
        }

        String content = chunk == null ? null : chunk.content();
        List<String> titles = parseTitles(content);
        if (titles.size() < AiProductPrompts.TITLE_COUNT) {
            log.warn("商品标题解析不足: expected={}, actual={}, content={}",
                    AiProductPrompts.TITLE_COUNT, titles.size(), content);
            throw new BusinessException(BaseErrorCode.OPERATE_FAIL.getCode(), "标题生成失败，请稍后重试");
        }
        return List.copyOf(titles.subList(0, AiProductPrompts.TITLE_COUNT));
    }

    /**
     * 解析标题：优先 JSON 对象，失败后退化为逐行提取
     */
    private List<String> parseTitles(String content) {
        JSONObject json = LlmJsonSupport.parseObj(content);
        if (json != null) {
            try {
                List<String> titles = distinct(LlmJsonSupport.strList(json.getJSONArray("titles")));
                if (!titles.isEmpty()) {
                    return titles;
                }
            } catch (Exception e) {
                log.warn("LLM 标题字段解析失败，退化按行提取: {}", content, e);
            }
        }
        return distinct(splitLines(content));
    }

    /**
     * 逐行提取标题（兜底模型未按 JSON 输出）
     */
    private List<String> splitLines(String content) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        String body = content.replace("```", " ").trim();
        if (body.startsWith("[") && body.endsWith("]")) {
            return parseArray(body);
        }
        List<String> titles = new ArrayList<>();
        for (String line : body.split("\\R")) {
            titles.add(line);
        }
        return titles;
    }

    /**
     * 解析 JSON 数组文本（解析失败返回空列表）
     */
    private List<String> parseArray(String body) {
        try {
            return JSONUtil.parseArray(body).toList(String.class);
        } catch (Exception e) {
            log.warn("LLM 标题数组解析失败: {}", body, e);
            return List.of();
        }
    }

    /**
     * 清洗并去重标题（保留首次出现的顺序）
     */
    private List<String> distinct(List<String> rawTitles) {
        LinkedHashSet<String> titles = new LinkedHashSet<>();
        for (String raw : rawTitles) {
            String title = clean(raw);
            if (!title.isEmpty()) {
                titles.add(title);
            }
        }
        return List.copyOf(titles);
    }

    /**
     * 去掉序号、列表符号、引号与行尾逗号
     */
    private String clean(String raw) {
        if (raw == null) {
            return "";
        }
        String title = raw.trim()
                .replaceFirst("^\\s*(?:[-*•]|\\d+[.、)])\\s*", "")
                .replaceFirst("[,，]\\s*$", "")
                .trim();
        if (title.length() > 1 && title.startsWith("\"") && title.endsWith("\"")) {
            title = title.substring(1, title.length() - 1).trim();
        }
        if (title.startsWith("{") || title.startsWith("[") || title.startsWith("}")
                || title.startsWith("]") || title.startsWith("```") || title.contains("titles")) {
            return "";
        }
        return title;
    }
}
