package com.newzkl.platform.base.common.ddd.model.vo;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import lombok.Data;

import java.io.IOException;
import java.io.Serializable;
import java.util.List;

/**
 * 运费模板信息 (SPU 详情附带, 由 SpuVO 经 @JsonUnwrapped prefix=freightTemplate 展开输出)
 *
 * <p>字段与 {@code FreightTemplateDTO} 一致, 去掉 {@code accountId} 和 BaseDTO 基础字段;
 * 嵌套类型 {@link FreePostConditionVO}/{@link RegionVO} 统一引用 ddd-model 公共 VO。</p>
 *
 * @author KC
 */
@Data
public class FreightTemplateInfo implements Serializable {

    /**
     * 名称
     */
    private String name;

    /**
     * 是否包邮
     */
    private CommonEnum.YesOrNo freePost;

    /**
     * 是否合并计算
     */
    private CommonEnum.YesOrNo isGroupCalculate;

    /**
     * 计价方式
     */
    private ExpressEnum.PriceType pricingManner;

    /**
     * 是否指定条件包邮
     */
    private CommonEnum.YesOrNo isFreePostCondition;

    /**
     * 是否默认模板
     */
    private CommonEnum.YesOrNo isDefault;

    /**
     * 包邮条件
     */
    @JsonDeserialize(using = ConditionDeserializer.class)
    private FreePostConditionVO freePostCondition;

    /**
     * 地区运费规则
     */
    private List<RegionVO> regionSpec;

    /** 外层展开前缀只作用于模板字段，条件对象内部仍按 type 和 value 读取。 */
    public static class ConditionDeserializer extends JsonDeserializer<FreePostConditionVO> {
        @Override
        public FreePostConditionVO deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            return context.readValue(parser, FreePostConditionVO.class);
        }
    }
}
