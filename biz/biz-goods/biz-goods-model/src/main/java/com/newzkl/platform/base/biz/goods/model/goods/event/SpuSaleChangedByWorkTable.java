package com.newzkl.platform.base.biz.goods.model.goods.event;

/**
 * 工单已通过并变更商品 SKU 或销售规格，供平台在当前事务内重新发起复审。
 *
 * @param spuId 商品主键
 */
public record SpuSaleChangedByWorkTable(Long spuId) {
}
