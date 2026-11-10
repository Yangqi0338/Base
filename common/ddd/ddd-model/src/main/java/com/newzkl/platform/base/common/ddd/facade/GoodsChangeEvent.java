package com.newzkl.platform.base.common.ddd.facade;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品变更事件
 *
 * <p>商品主数据或价格发生变更后发布，供铺货域等下游刷新快照并按变更类型联动。
 * 变更类型由 {@link ChangeType} 区分，采购价变更同时携带是否严格上涨标记。</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GoodsChangeEvent implements Serializable {

    /**
     * 商品主键
     */
    private Long spuId;

    /**
     * 变更类型
     *
     * @see ChangeType
     */
    private Integer changeType;

    /**
     * 采购价是否严格上涨
     *
     * <p>仅采购价变更类型有意义；任一提交 SKU 新采购价严格大于原采购价时为 true</p>
     */
    private Boolean priceUp;

    /**
     * 本次变更的 SKU 主键集合
     */
    private List<Long> skuIdList;

    /**
     * 业务真实发生时间
     */
    private LocalDateTime changedAt;

    /**
     * 商品变更类型
     */
    @Getter
    @AllArgsConstructor
    public enum ChangeType {
        /** 采购价变更 */
        PURCHASE_PRICE(1, "采购价变更"),
        ;

        private final Integer code;
        private final String value;
    }
}
