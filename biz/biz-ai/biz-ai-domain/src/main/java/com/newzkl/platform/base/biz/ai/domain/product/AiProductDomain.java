package com.newzkl.platform.base.biz.ai.domain.product;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.agent.support.LlmJsonSupport;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi;
import com.newzkl.platform.base.biz.ai.model.event.AiTaskFinishEvent;
import com.newzkl.platform.base.biz.ai.model.product.AiProductParamVO;
import com.newzkl.platform.base.biz.ai.model.product.AiProductSubtitleParamsRes;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 商品 AI 能力领域
 *
 * <p>当前提供标题生成与副标题/属性参数生成：组装多模态提示词调用 AI，结果仅作为建议返回，不落库</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiProductDomain {

    /**
     * 模型不宜输出的占位值，命中即丢弃
     */
    private static final Set<String> PLACEHOLDER_VALUES = Set.of(
            "未知", "不详", "无法确认", "不确定", "暂无", "n/a", "na", "null", "none", "-", "—");

    /**
     * 模型拒答或声明信息不足的措辞，命中即视为无有效信息
     */
    private static final List<String> REFUSAL_KEYWORDS = List.of(
            "无法确认", "无法判断", "无法识别", "无法提供", "不能确定", "信息不足", "抱歉");

    private final AiChatGateway chatGateway;

    private final AiGenerateEventApi eventApi;

    /**
     * 根据商品图片生成标题
     *
     * @param accountId  当前登录供应商账号 ID
     * @param spuId      关联商品主键, 可空
     * @param imageUrls  商品图片链接（非空）
     * @param userPrompt 用户补充要求（可为空）
     * @return 3 条互不重复的标题
     */
    public List<String> generateTitles(Long accountId, Long spuId, List<String> imageUrls, String userPrompt) {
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
        // 生成成功旁路投递跑马灯完成事件, 投递失败不影响返回; 标题无任务号, 以调用级雪花号占幂等键
        eventApi.publishFinish(new AiTaskFinishEvent(String.valueOf(SnowflakeGenerator.getSnowflakeId()),
                accountId, AiTaskFinishEvent.SCENE_TITLE, AiProductPrompts.TITLE_COUNT, spuId,
                LocalDateTime.now(), null, null));
        return List.copyOf(titles.subList(0, AiProductPrompts.TITLE_COUNT));
    }

    /**
     * 根据商品图、吊牌图与主标题生成副标题与属性参数建议
     *
     * <p>只返回建议供前端填表，不落库；模型无法确认有效信息时返回空副标题与空参数，属正常结果而非失败
     *
     * @param imageUrls    商品图片链接（非空，按前端顺序传入）
     * @param tagImageUrls 吊牌图片链接（可为空）
     * @param mainTitle    商品主标题
     * @return 副标题与属性参数建议
     */
    public AiProductSubtitleParamsRes generateParams(List<String> imageUrls, List<String> tagImageUrls,
                                                     String mainTitle) {
        List<String> productImages = imageUrls == null ? List.of() : imageUrls;
        List<String> tagImages = tagImageUrls == null ? List.of() : tagImageUrls;
        List<String> allImages = new ArrayList<>(productImages.size() + tagImages.size());
        allImages.addAll(productImages);
        allImages.addAll(tagImages);

        List<AiChatMessage> messages = List.of(
                new AiChatMessage(AiChatRole.SYSTEM, AiProductPrompts.subtitleParamsSystemPrompt()),
                new AiChatMessage(AiChatRole.USER, AiProductPrompts.buildSubtitleParamsUserPrompt(
                        productImages.size(), tagImages.size(), mainTitle)));

        AiChatChunk chunk;
        try {
            chunk = chatGateway.complete(AiChatRequest.withImages(messages, allImages));
        } catch (Exception e) {
            log.error("商品副标题与参数生成调用失败", e);
            throw new BusinessException(BaseErrorCode.OPERATE_FAIL.getCode(), "商品信息生成失败，请稍后重试");
        }
        return parseSubtitleParams(chunk == null ? null : chunk.content());
    }

    /**
     * 根据商品图片与主标题生成卖点短标签
     *
     * <p>只返回建议供前端选择，不落库；模型无法提炼有效卖点时返回空列表，属正常结果而非失败
     *
     * @param imageUrls 商品图片链接（非空）
     * @param mainTitle 商品主标题（可为空）
     * @return 卖点短标签，最多 5 条
     */
    public List<String> generateSellingPoints(List<String> imageUrls, String mainTitle) {
        List<AiChatMessage> messages = List.of(
                new AiChatMessage(AiChatRole.SYSTEM, AiProductPrompts.sellingPointSystemPrompt()),
                new AiChatMessage(AiChatRole.USER, AiProductPrompts.buildSellingPointUserPrompt(
                        imageUrls.size(), mainTitle)));

        AiChatChunk chunk;
        try {
            chunk = chatGateway.complete(AiChatRequest.withImages(messages, imageUrls));
        } catch (Exception e) {
            log.error("商品卖点生成调用失败", e);
            throw new BusinessException(BaseErrorCode.OPERATE_FAIL.getCode(), "卖点生成失败，请稍后重试");
        }
        return parseSellingPoints(chunk == null ? null : chunk.content());
    }

    /**
     * 解析卖点：优先 JSON 对象，无有效字段或解析失败后退化为逐行提取
     */
    private List<String> parseSellingPoints(String content) {
        List<String> rawPoints = List.of();
        JSONObject json = LlmJsonSupport.parseObj(content);
        if (json != null) {
            try {
                rawPoints = LlmJsonSupport.strList(json.getJSONArray("sellingPoints"));
            } catch (Exception e) {
                log.warn("LLM 卖点字段解析失败，退化按行提取: {}", content, e);
            }
        }
        if (rawPoints.isEmpty()) {
            rawPoints = splitLines(content);
        }
        return toSellingPoints(rawPoints);
    }

    /**
     * 清洗卖点并去重，超长与 JSON 残片丢弃，最多保留配置条数
     */
    private List<String> toSellingPoints(List<String> rawPoints) {
        LinkedHashSet<String> points = new LinkedHashSet<>();
        for (String raw : rawPoints) {
            String point = clean(raw);
            if (point.isEmpty() || point.contains("sellingPoints") || isRefusal(point)) {
                continue;
            }
            if (point.length() > AiProductPrompts.SELLING_POINT_MAX_LENGTH) {
                log.warn("卖点超长已丢弃: {}", point);
                continue;
            }
            points.add(point);
            if (points.size() >= AiProductPrompts.SELLING_POINT_COUNT) {
                break;
            }
        }
        return List.copyOf(points);
    }

    /**
     * 解析副标题与参数：优先 JSON 对象，无有效信息或解析失败后退化为逐行提取
     */
    private AiProductSubtitleParamsRes parseSubtitleParams(String content) {
        JSONObject json = LlmJsonSupport.parseObj(content);
        if (json != null) {
            String subTitle = cleanSubTitle(json.getStr("subTitle"));
            List<AiProductParamVO> params = parseParams(json.getJSONArray("params"));
            if (!subTitle.isEmpty() || !params.isEmpty()) {
                return new AiProductSubtitleParamsRes(subTitle, params);
            }
        }
        return parseSubtitleParamsByLines(content);
    }

    /**
     * 解析 JSON 参数数组，省略占位值并按名称去重
     */
    private List<AiProductParamVO> parseParams(JSONArray array) {
        if (array == null || array.isEmpty()) {
            return List.of();
        }
        Map<String, String> merged = new LinkedHashMap<>();
        for (Object item : array) {
            if (!(item instanceof JSONObject obj)) {
                continue;
            }
            String name = cleanParamText(obj.getStr("name"));
            String value = cleanParamText(obj.getStr("value"));
            if (name.isEmpty() || value.isEmpty()) {
                continue;
            }
            merged.putIfAbsent(name, value);
        }
        return toParams(merged);
    }

    /**
     * 逐行提取副标题与参数（兜底模型未按 JSON 输出）
     */
    private AiProductSubtitleParamsRes parseSubtitleParamsByLines(String content) {
        if (content == null || content.isBlank()) {
            return new AiProductSubtitleParamsRes("", List.of());
        }
        String subTitle = "";
        Map<String, String> merged = new LinkedHashMap<>();
        for (String rawLine : content.replace("```", " ").split("\\R")) {
            String line = rawLine.trim().replaceFirst("^\\s*(?:[-*•]|\\d+[.、)])\\s*", "").trim();
            if (line.isEmpty() || isRefusal(line) || line.contains("subTitle") || line.contains("params")
                    || line.startsWith("{") || line.startsWith("[")
                    || line.startsWith("}") || line.startsWith("]")) {
                continue;
            }
            int separator = separatorIndex(line);
            if (separator > 0) {
                String name = cleanParamText(line.substring(0, separator));
                String value = cleanParamText(line.substring(separator + 1));
                if (!name.isEmpty() && !value.isEmpty()) {
                    merged.putIfAbsent(name, value);
                }
                continue;
            }
            if (subTitle.isEmpty()) {
                subTitle = cleanSubTitle(line);
            }
        }
        return new AiProductSubtitleParamsRes(subTitle, toParams(merged));
    }

    /**
     * 定位"名称: 值"的首个分隔符，未找到返回 -1
     */
    private int separatorIndex(String line) {
        int colon = line.indexOf(':');
        int fullWidthColon = line.indexOf('：');
        if (colon < 0) {
            return fullWidthColon;
        }
        return fullWidthColon < 0 ? colon : Math.min(colon, fullWidthColon);
    }

    /**
     * 清洗副标题，命中占位值或 JSON 残片视为无值
     */
    private String cleanSubTitle(String raw) {
        String subTitle = cleanParamText(raw);
        if (subTitle.isEmpty() || isRefusal(subTitle) || subTitle.startsWith("{") || subTitle.startsWith("[")
                || subTitle.contains("subTitle") || subTitle.contains("params")) {
            return "";
        }
        return subTitle;
    }

    /**
     * 是否包含模型拒答或信息不足的措辞
     */
    private boolean isRefusal(String text) {
        return REFUSAL_KEYWORDS.stream().anyMatch(text::contains);
    }

    /**
     * 清洗参数名/值：去引号与首尾空白，占位值视为无值
     */
    private String cleanParamText(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.trim()
                .replaceFirst("^[\"'“”‘’]", "")
                .replaceFirst("[\"'“”‘’]$", "")
                .trim();
        if (text.isEmpty() || PLACEHOLDER_VALUES.contains(text.toLowerCase(Locale.ROOT))) {
            return "";
        }
        return text;
    }

    /**
     * 参数映射转列表，超过上限的部分丢弃
     */
    private List<AiProductParamVO> toParams(Map<String, String> merged) {
        List<AiProductParamVO> params = new ArrayList<>(merged.size());
        for (Map.Entry<String, String> entry : merged.entrySet()) {
            if (params.size() >= AiProductPrompts.MAX_PARAM_COUNT) {
                break;
            }
            params.add(new AiProductParamVO(entry.getKey(), entry.getValue()));
        }
        return List.copyOf(params);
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
