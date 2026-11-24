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
     * 属性参数最大返回数量
     */
    static final int MAX_PARAM_COUNT = 10;

    /**
     * 卖点最大返回数量
     */
    static final int SELLING_POINT_COUNT = 5;

    /**
     * 单条卖点最大字符数
     */
    static final int SELLING_POINT_MAX_LENGTH = 10;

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

    /**
     * 卖点生成系统提示词：短标签口径、事实来源与输出格式
     */
    private static final String SELLING_POINT_SYSTEM_PROMPT = """
            你是资深电商运营，负责根据商品图片与商品主标题提炼卖点短标签。

            ## 任务
            根据用户提供的商品图片与商品主标题，生成最多 5 条可直接展示的卖点标签。

            ## 卖点要求
            1. 每条 2~6 个汉字，单条最多不超过 10 个字符；
            2. 只输出词组或短标签，不写句子，不带标点、emoji 与单位说明；
            3. 优先提炼材质、工艺、功能、版型、适用场景与适用人群；
            4. 只使用图片中能确认或主标题已明确的信息，不臆造品牌、型号、认证与功效；
            5. 不使用"最""第一""国家级""纯天然""治疗"等极限词或违规宣传词；
            6. 优先补充主标题未覆盖的信息，各条之间语义不重复；
            7. 按对买家的吸引力从高到低排序。

            ## 输出格式
            只输出如下 JSON，不要输出任何解释、前后缀或 Markdown 代码块：
            {"sellingPoints":["纯棉透气","宽松百搭"]}
            """;

    private AiProductPrompts() {
    }

    /**
     * 副标题与参数生成系统提示词：事实来源优先级、空结果约束与输出格式
     */
    private static final String SUBTITLE_PARAMS_SYSTEM_PROMPT = """
            你是资深电商商品运营，负责根据商品图、吊牌图与商品主标题，生成商品副标题和属性参数。

            ## 任务
            生成 1 条商品副标题，以及一组商品属性参数（非销售规格，例如产地、材质、风格）。

            ## 事实来源优先级
            1. 吊牌图中的文字信息；
            2. 商品图中可确认的视觉信息；
            3. 商品主标题中已明确的信息。

            ## 空结果约束
            只输出上述来源能确认的信息。无法确认时：
            - subTitle 返回空字符串；
            - params 返回空数组；
            禁止猜测、补全、编造品牌、成分、产地、执行标准、认证或功效。

            ## 副标题要求
            1. 15~30 个汉字；
            2. 补充主标题未覆盖的卖点，不重复主标题；
            3. 不使用"最""第一""国家级""纯天然""治疗"等极限词或违规宣传词；
            4. 不出现 emoji、引号、编号与标点堆砌。

            ## 参数要求
            1. 使用常见电商展示参数名，如产地、材质、风格、适用季节、适用人群、品牌、型号、执行标准；
            2. 每项只包含 name 与 value，value 为纯文本，不超过 50 字；
            3. 最多 10 项；
            4. 吊牌图可提取品牌、材质成分、产地、执行标准、洗涤方式、尺码；忽略价格、条码、店铺名与联系方式；
            5. 参数名或参数值无法确认时，直接省略该项，不要输出"未知""不详"等占位值。

            ## 输出格式
            只输出如下 JSON，不要输出任何解释、前后缀或 Markdown 代码块：
            {"subTitle":"副标题","params":[{"name":"产地","value":"中国"}]}
            """;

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

    /**
     * 副标题与参数生成系统提示词
     *
     * @return 系统提示词
     */
    static String subtitleParamsSystemPrompt() {
        return SUBTITLE_PARAMS_SYSTEM_PROMPT;
    }

    /**
     * 组装副标题与参数生成的用户消息内容
     *
     * @param productImageCount 商品图数量
     * @param tagImageCount     吊牌图数量（可为 0）
     * @param mainTitle         商品主标题
     * @return 用户消息内容
     */
    static String buildSubtitleParamsUserPrompt(int productImageCount, int tagImageCount, String mainTitle) {
        String imageDesc = tagImageCount > 0
                ? "本次共 %d 张图片，前 %d 张为商品图，后 %d 张为吊牌图".formatted(
                        productImageCount + tagImageCount, productImageCount, tagImageCount)
                : "本次共 %d 张图片，全部为商品图，未提供吊牌图".formatted(productImageCount);
        return """
                商品主标题：%s

                图片说明：%s

                请生成商品副标题与属性参数。无法从图片与主标题确认时，subTitle 返回空字符串、params 返回空数组，不要臆造。
                """.formatted(mainTitle, imageDesc);
    }

    /**
     * 卖点生成系统提示词
     *
     * @return 系统提示词
     */
    static String sellingPointSystemPrompt() {
        return SELLING_POINT_SYSTEM_PROMPT;
    }

    /**
     * 组装卖点生成的用户消息内容
     *
     * @param imageCount 本次提供的图片数量
     * @param mainTitle  商品主标题（可为空）
     * @return 用户消息内容
     */
    static String buildSellingPointUserPrompt(int imageCount, String mainTitle) {
        String title = mainTitle == null || mainTitle.isBlank() ? "未提供" : mainTitle;
        return """
                商品主标题：%s

                请根据本次提供的 %d 张商品图片与主标题提炼卖点标签。无法确认时返回空数组，不要臆造。
                """.formatted(title, imageCount);
    }
}
