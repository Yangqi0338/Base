package com.newzkl.platform.base.biz.ai.domain.product;

/**
 * 商品 AI 能力提示词
 *
 * <p>按能力拆分提示词，后续卖点、详情等能力在此追加，不互相覆盖</p>
 */
final class AiProductPrompts {

    /**
     * 期望返回的标题数量
     */
    static final int TITLE_COUNT = 3;

    /**
     * 未提供补充要求时的默认提炼口径
     */
    private static final String DEFAULT_TITLE_REQUIREMENT =
            "未提供补充要求，请从图片中的商品主体、品类、材质、风格与使用场景提炼核心卖点";

    /**
     * 标题生成系统提示词：角色、标题规则与输出格式
     */
    private static final String TITLE_SYSTEM_PROMPT = """
            你是资深电商运营，负责根据商品图片生成高点击率的商品标题。

            ## 任务
            根据用户提供的商品图片与补充要求，生成 3 条互不相同的商品标题。

            ## 标题要求
            1. 每条 8~30 个汉字，英文与数字按字符计，总字符不能超过60；
            2. 结构为：核心品类词 + 关键卖点/材质/规格 + 适用人群或场景 + 风格修饰；
            3. 只使用图片中能确认或用户明确提供的信息，不臆造品牌、型号、认证与功效；
            4. 不使用"最""第一""国家级""纯天然""治疗"等极限词或违规宣传词；
            5. 3 条标题在卖点组合、语序、人群或场景上要有明显差异；
            6. 不出现 emoji、引号、编号与标点堆砌。

            ## 输出格式
            只输出如下 JSON，不要输出任何解释、前后缀或 Markdown 代码块：
            {"titles":["标题1","标题2","标题3"]}
            """;

    private AiProductPrompts() {
    }

    /**
     * 标题生成系统提示词
     *
     * @return 系统提示词
     */
    static String titleSystemPrompt() {
        return TITLE_SYSTEM_PROMPT;
    }

    /**
     * 组装标题生成的用户消息内容
     *
     * @param imageCount 本次提供的图片数量
     * @param userPrompt 用户补充要求（可为空）
     * @return 用户消息内容
     */
    static String buildTitleUserPrompt(int imageCount, String userPrompt) {
        String requirement = userPrompt == null || userPrompt.isBlank()
                ? DEFAULT_TITLE_REQUIREMENT
                : userPrompt.trim();
        return """
                请根据本次提供的 %d 张商品图片生成 3 条商品标题。

                补充要求：%s
                """.formatted(imageCount, requirement);
    }
}
