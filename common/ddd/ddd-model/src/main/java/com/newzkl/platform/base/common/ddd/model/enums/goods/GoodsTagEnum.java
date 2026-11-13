package com.newzkl.platform.base.common.ddd.model.enums.goods;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.vo.GoodsTagVO;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 商品标签枚举
 *
 * <p>标签文案、分组与展示优先级只在此维护; 未接入业务判断的标签只保留定义, 不对外输出</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum GoodsTagEnum implements IEnum<Integer> {
    /** 知链·已存证 */
    CHAIN_EVIDENCE(1, "知链·已存证", Type.CONTENT, 1),
    /** 短视频 */
    SHORT_VIDEO(2, "短视频", Type.CONTENT, 2),
    /** 低售后率 */
    LOW_REFUND_RATE(3, "低售后率", Type.SERVICE, 3),
    /** 七天无理由 */
    SEVEN_DAY_NO_REASON(4, "七天无理由", Type.SERVICE, 4),
    /** 48小时发货 */
    DELIVER_WITHIN_48H(5, "48小时发货", Type.SERVICE, 5),
    /** 包邮 */
    FREE_POST(6, "包邮", Type.SERVICE, 6),
    /** 供货稳定 */
    STABLE_SUPPLY(7, "供货稳定", Type.SERVICE, 7),
    ;
    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;
    private final Type type;
    private final Integer priority;

    /**
     * 标签分组
     */
    @Getter
    @AllArgsConstructor
    public enum Type implements IEnum<Integer> {
        /** 供货服务 */
        SERVICE(1, "供货服务"),
        /** 内容能力 */
        CONTENT(2, "内容能力"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 解析商品标签
     *
     * <p>本期判断「短视频」与「48小时发货」, 其余标签只保留枚举定义</p>
     *
     * @param deliverTimeType 发货时效类型
     * @param uploadVideoFlag 是否上传短视频 1 是 0 否
     * @return 按优先级从高到低排序的标签列表, 无命中为空列表
     */
    public static List<GoodsTagVO> resolve(SpuEnum.DeliverTimeType deliverTimeType, Integer uploadVideoFlag) {
        List<GoodsTagEnum> hits = new ArrayList<>();
        if (uploadVideoFlag != null && uploadVideoFlag == 1) {
            hits.add(SHORT_VIDEO);
        }
        if (SpuEnum.DeliverTimeType.DAY_LESS_2 == deliverTimeType) {
            hits.add(DELIVER_WITHIN_48H);
        }
        hits.sort(Comparator.comparing(GoodsTagEnum::getPriority));
        return hits.stream().map(GoodsTagEnum::toVO).toList();
    }

    /**
     * 构建出参标签
     *
     * @return 标签出参
     */
    public GoodsTagVO toVO() {
        GoodsTagVO vo = new GoodsTagVO();
        vo.setCode(code);
        vo.setName(value);
        vo.setType(type.getCode());
        return vo;
    }
}
