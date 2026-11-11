package com.newzkl.platform.base.biz.ai.domain.agent.strategy.bi;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BiIntentAnalyzerTest {

    private final BiIntentAnalyzer analyzer = new BiIntentAnalyzer();

    @Test
    void reportQuestionWhenCategoryAndReportWordsAppear() {
        String message = "查询洗面奶类目90天行业分析报告，输出市场规模、价格带分布、TOP10热销商品、用户正负向评价、热门短视频卖点。";

        assertEquals(AiEnum.BiIntent.INDUSTRY_REPORT, analyzer.analyze(message));
    }

    @Test
    void reportQuestionWhenIndustryAnalysisRequested() {
        assertEquals(AiEnum.BiIntent.INDUSTRY_REPORT, analyzer.analyze("做一份美妆行业分析"));
        assertEquals(AiEnum.BiIntent.INDUSTRY_REPORT, analyzer.analyze("护肤品市场研究"));
    }

    @Test
    void dataQueryWhenNoSubjectWord() {
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze("近30天销量分析报告"));
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze("本月结算金额是多少"));
    }

    @Test
    void dataQueryWhenSubjectWordNotAdjacentAnalysisWord() {
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze("类目销量分析"));
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze("品类销售报告"));
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze("华东市场销售额报告"));
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze("类目销售数据分析"));
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze("这个行业怎么样"));
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze("市场价多少"));
    }

    @Test
    void reportQuestionWhenSubjectWordDirectlyFollowedByAnalysisWord() {
        assertEquals(AiEnum.BiIntent.INDUSTRY_REPORT, analyzer.analyze("洗面奶市场分析"));
        assertEquals(AiEnum.BiIntent.INDUSTRY_REPORT, analyzer.analyze("帮我出一份行业报告"));
    }

    @Test
    void dataQueryWhenMessageBlank() {
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze(""));
        assertEquals(AiEnum.BiIntent.DATA_QUERY, analyzer.analyze(null));
    }
}
