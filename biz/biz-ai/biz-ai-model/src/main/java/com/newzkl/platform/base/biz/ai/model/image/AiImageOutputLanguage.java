package com.newzkl.platform.base.biz.ai.model.image;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 生图文案输出语言
 *
 * <p>仅对商品套图的卖点图与 A+ 图生效; 序列化按供应商语言码</p>
 */
@Getter
@AllArgsConstructor
public enum AiImageOutputLanguage {

    /** 英语 */
    EN("en", "英语"),
    /** 中文 */
    ZH("zh", "中文"),
    /** 日语 */
    JA("ja", "日语"),
    /** 俄语 */
    RU("ru", "俄语"),
    /** 意大利语 */
    IT("it", "意大利语"),
    /** 法语 */
    FR("fr", "法语"),
    /** 西班牙语 */
    ES("es", "西班牙语"),
    /** 德语 */
    DE("de", "德语"),
    /** 韩语 */
    KO("ko", "韩语"),
    /** 泰语 */
    TH("th", "泰语"),
    /** 葡萄牙语 */
    PT("pt", "葡萄牙语"),
    /** 马来语 */
    MS("ms", "马来语"),
    /** 荷兰语 */
    NL("nl", "荷兰语"),
    /** 波兰语 */
    PL("pl", "波兰语"),
    /** 瑞典语 */
    SV("sv", "瑞典语"),
    /** 土耳其语 */
    TR("tr", "土耳其语"),
    ;

    @JsonValue
    private final String code;
    private final String value;

    /**
     * 按语言码取枚举
     *
     * @param code 语言码
     * @return 匹配枚举, 未匹配返回 null
     */
    public static AiImageOutputLanguage getByCode(String code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equalsIgnoreCase(code))
                .findFirst()
                .orElse(null);
    }
}
