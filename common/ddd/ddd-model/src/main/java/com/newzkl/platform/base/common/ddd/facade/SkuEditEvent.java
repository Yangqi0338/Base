package com.newzkl.platform.base.common.ddd.facade;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * SKU 变更事件
 *
 * <p>SKU 新增 / 删除 / 规格更新 / 改价四个 tag 共用本负载 事件类型由 tag 区分
 * 见 EventApi#publishSkuAdd / publishSkuDelete / publishSkuEdit / publishSkuPrice</p>
 *
 * @author muc_fang
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SkuEditEvent implements Serializable {
    /**
     * 商品ID
     */
    private Long spuId;
    /**
     * 供应商账号(归属主体)
     * @ext 集合进出类事件(新增/删除, 含 SPU 上下架时的整体进出)必带, 供订阅方按主体统计而无需反查商品域;
     * 规格更新与改价类事件不承载归属维度, 为 null
     */
    private Long accountId;
    /**
     * SKU_ID集合
     */
    private List<Long> skuIdList;
    /**
     * 业务真实发生时间(由生产方携带)
     */
    private LocalDateTime occurredAt;
    /**
     * 采购价是否严格上涨
     * @ext 仅改价事件有值; null 表示非采购价修改(如审核期改价), true/false 表示本次采购价修改是否严格上涨
     */
    private Boolean priceUp;
}
