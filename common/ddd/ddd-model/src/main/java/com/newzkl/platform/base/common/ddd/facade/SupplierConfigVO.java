package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

import java.io.Serializable;

/**
 * 供应商配置
 *
 * <p>字典 {@code SUPPLIER_CONFIG} (1004) 的 JSON 结构, 算力兑换比例与供应商字段同存一份配置;
 * 供财务域写入与商品域只读复用, 避免同一 JSON 契约在多处重复定义</p>
 */
@Data
public class SupplierConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 保证金扣除比例
     */
    private Integer depositSettleSub;

    /**
     * 商品位费用 (分/个)
     */
    private Integer skuSpaceFee;

    /**
     * 商品位最小购买数量
     */
    private Integer purchaseMinimumNum;

    /**
     * 提现手续费比例
     */
    private Integer withdrawRate;

    /**
     * 是否跳过保证金审核 (1 跳过, 提交即视为审核通过直接入账; 其余走人工审核)
     */
    private Integer skipPromiseAudit;

    /**
     * 算力兑换比例: 1 分 = N 算力, 正整数
     *
     * <p>未配置时为空, 充值链路据此拒绝充值, 不内置默认比例</p>
     */
    private Integer ratio;
}
