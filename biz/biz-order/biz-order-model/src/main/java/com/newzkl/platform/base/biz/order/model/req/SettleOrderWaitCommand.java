package com.newzkl.platform.base.biz.order.model.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;

import lombok.Data;

/**
* 待结算订单信息表
* @author fang
*/
@Data
public class SettleOrderWaitCommand {
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 交易单号
     */
    private String orderNo;
    /**
     * sku订单ID
     */
    private Long skuOrderId;
    /**
     * 类型 0 商品 1 运费 2 售后冲正
     */
    private Integer type;
    /**
     * 订单结算金额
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
     * 售后单ID
     */
    private Long refundId;
    /**
     * 售后状态
     *
     * <p>仅 type=2 售后冲正行需要: 落库后供结算 job 判断该行来源售后单的终态。
     * 正向待结算行可空, 落库时按默认进行中处理。</p>
     */
    private RefundEnum.State refundState;
    /**
     * 原结算单ID
     *
     * <p>仅 type=2 售后冲正行需要: 生成反向结算单时回填 {@code reverse_of_record_id}。</p>
     */
    private Long sourceSettleRecordId;
}
