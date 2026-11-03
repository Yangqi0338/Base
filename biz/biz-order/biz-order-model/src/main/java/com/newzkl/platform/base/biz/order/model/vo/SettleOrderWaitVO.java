package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 待结算订单信息表 (结算类型明细出参)
 *
 * <p>字段名沿用 new-scm 同名 VO 以便前端少改, 但三处已按新模型正名:
 * ① 原 {@code spuOrderId} 拆为 {@code orderNo} + {@code orderId} —— Base 已无 spu_order 表,
 * 沿用该名会误导; ② {@code skuName} 承载 SKU 规格属性 JSON (旧 {@code sku_sale_attribute});
 * ③ {@code settleState} 二态 0 未结算 / 1 已结算, 不再有 2 已撤销。</p>
 *
 * <p>数据来源为 settle_order 行内 JSON 明细快照与订单级快照列, 读路径不访问 order / sku_order。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SettleOrderWaitVO extends BaseRes {

    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 交易单号
     */
    private String orderNo;
    /**
     * 订单主键
     */
    private Long orderId;
    /**
     * sku订单ID
     */
    private Long skuOrderId;
    /**
     * 类型 0 商品 1 运费 2 售后冲正
     */
    private SettleEnum.ItemSource type;
    /**
     * 订单结算金额 (负额行为负数)
     *
     * <p>用 Money 而非分数字面量: 全模块金额出参统一为元字符串 (JacksonConfig 装配),
     * 若出 Long 分, 前端 toYuan 会把数字当元处理, 显示放大 100 倍。</p>
     */
    private Money orderMoney;
    /**
     * SPU_ID
     */
    private Long spuId;
    /**
     * SKU_ID
     */
    private Long skuId;
    /**
     * sku数量
     */
    private Integer skuCount;
    /**
     * 结算状态
     */
    private Integer settleState;
    /**
     * 结算时间
     */
    private LocalDateTime settleTime;
    /**
     * SPU 主图快照
     */
    private String spuImg;
    /**
     * SPU 名称快照
     */
    private String spuName;
    /**
     * SKU 规格属性快照 (JSON, 前端 toSkuText 解析)
     */
    private String skuName;
    /**
     * 售后状态
     */
    private Integer refundState;
    /**
     * 售后单ID
     */
    private Long refundId;
    /**
     * 下单时间 (快照)
     */
    private LocalDateTime createOrderTime;
}
