package com.newzkl.platform.base.biz.market.model.vo.relation;

/**
 * 市场商品分类
 *
 * @param id 分类 ID
 * @param name 分类名称
 * @param pid 父分类 ID
 * @param img 分类图片
 */
public record MarketGoodsCategoryRes(Long id, String name, Long pid, String img) {
}
