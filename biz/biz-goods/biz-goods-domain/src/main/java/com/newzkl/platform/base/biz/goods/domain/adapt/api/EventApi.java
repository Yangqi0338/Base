package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import java.util.List;

/**
 * 商品业务事件出站端口
 *
 * <p>对齐 biz-order {@code LocalMessageApi}: goods 域写完主数据后经本端口发布商品业务事件,
 * infra 实现经 {@code MQUtil} 投到各自 tag。本端口只描述「商品发生了什么」, 不含收件人概念,
 * 也不知道有哪些订阅方 —— 订阅方自行反查收件人并决定推送形态</p>
 *
 * @author KC
 */
public interface EventApi {

    /**
     * 发布 SPU 基础信息变更事件
     *
     * @param spuId SPU 主键
     */
    void publishSpuEdit(Long spuId);

    /**
     * 发布 SKU 更新事件
     *
     * <p>仅承载"已有 SKU 被修改" 新增与删除各有独立事件 订阅方按 tag 区分动作语义</p>
     *
     * @param spuId SPU 主键
     * @param skuIdList 更新的 SKU 主键列表
     */
    void publishSkuEdit(Long spuId, List<Long> skuIdList);

    /**
     * 发布 SKU 新增事件
     *
     * <p>SKU 进入所属供应商的"在架 SKU 集合"(含 SPU 上架时的整体进入), 故负载带归属账号:
     * 订阅方按主体统计时无需再反查商品域</p>
     *
     * @param spuId SPU 主键
     * @param accountId 归属供应商账号
     * @param skuIdList 新增的 SKU 主键列表
     */
    void publishSkuAdd(Long spuId, Long accountId, List<Long> skuIdList);

    /**
     * 发布 SKU 规格删除事件
     *
     * <p>SKU 移出所属供应商的"在架 SKU 集合"(含 SPU 下架时的整体移出), 故负载带归属账号</p>
     *
     * @param spuId SPU 主键
     * @param accountId 归属供应商账号
     * @param skuIdList 删除的 SKU 主键列表
     */
    void publishSkuDelete(Long spuId, Long accountId, List<Long> skuIdList);

    /**
     * 发布 SPU 上下架事件
     *
     * <p>按 spuId 逐条投递 每条消息只带自己那一个 spuId</p>
     *
     * @param spuIdList SPU 主键列表
     * @param sourceState 原销售状态 未知传 null
     * @param newState 新销售状态
     */
    void publishSaleState(List<Long> spuIdList, Integer sourceState, Integer newState);

    /**
     * 发布 SKU 价格变更事件
     *
     * <p>审核通过链路只通知价格变化, 调用方无需关心涨跌, 内部按 {@code priceUp = null} 投递</p>
     *
     * @param spuId SPU 主键
     * @param skuIdList 改价的 SKU 主键列表
     */
    void publishSkuPrice(Long spuId, List<Long> skuIdList);

    /**
     * 发布 SKU 价格变更事件
     *
     * <p>平台改采购价时携带涨跌方向, 订阅方据此决定是否联动下架</p>
     *
     * @param spuId SPU 主键
     * @param skuIdList 改价的 SKU 主键列表
     * @param priceUp 采购价是否严格上涨; null 表示非采购价修改
     */
    void publishSkuPrice(Long spuId, List<Long> skuIdList, Boolean priceUp);

    /**
     * 发布 SPU 审核通过事件
     *
     * <p>审核通过会同时置 {@code state=SALE} 直接上架, 故调用方还须补发 SKU 进入在架集合事件</p>
     *
     * @param spuId SPU 主键
     * @param accountId 归属供应商账号
     */
    void publishSpuAuditPass(Long spuId, Long accountId);

    /**
     * 发布 SPU 审核拒绝事件
     *
     * @param spuId SPU 主键
     * @param accountId 归属供应商账号
     */
    void publishSpuAuditRefuse(Long spuId, Long accountId);

    /**
     * 发布 SPU 审核终止事件
     *
     * @param spuId SPU 主键
     * @param accountId 归属供应商账号
     */
    void publishSpuAuditStop(Long spuId, Long accountId);

    /**
     * 发布 SKU 库存变更事件
     *
     * <p>库存原子扣减/增加后投递，订阅方按 tag {@code stock:change} 消费</p>
     *
     * @param skuId    SKU 主键
     * @param spuId    SPU 主键（冗余，供订阅方聚合商品维度使用）
     * @param delta    变更量（负=扣减，正=增加）
     * @param orderNo  关联单号（无则传 null）
     */
    void publishStockChange(Long skuId, Long spuId, int delta, String orderNo);
}
