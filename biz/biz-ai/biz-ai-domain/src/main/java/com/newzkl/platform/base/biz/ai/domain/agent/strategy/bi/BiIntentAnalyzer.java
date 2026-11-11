package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 经营助手用户意图分析
 *
 * <p>按关键词判定问题类型，未识别到报告诉求时一律按数据查询处理</p>
 */
@Component
public class BiIntentAnalyzer {

    /**
     * 行业分析报告诉求：主体词后紧跟分析类用词（允许空白）
     *
     * <p>要求紧邻，避免「类目销量分析」「市场销售额报告」这类站内数据问题被误判为行业报告</p>
     */
    private static final Pattern REPORT_PATTERN =
            Pattern.compile("(行业|市场|类目|品类)\\s*(分析|研究|洞察|调研|报告)");

    /**
     * 分析用户问题意图
     *
     * @param message 用户问题
     * @return 问题意图，无法识别时为数据查询
     */
    public AiEnum.BiIntent analyze(String message) {
        if (message == null || message.isBlank()) {
            return AiEnum.BiIntent.DATA_QUERY;
        }
        return REPORT_PATTERN.matcher(message).find() ? AiEnum.BiIntent.INDUSTRY_REPORT : AiEnum.BiIntent.DATA_QUERY;
    }
}
