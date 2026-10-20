package com.newzkl.platform.base.biz.order.model.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.Data;

/**
 * 反向结算单创建入参
 *
 * <p>由售后通过分支在"该 SKU 已结算"时调用 {@code SettleDomain#createReverseSettle}。
 * 冲正金额取正数 (按已签口径: 供应商侧冲正额 = 采购价 × 退款数量), 结算 job 汇总时按减项处理。
 * {@code refundId} 为幂等键, 同一售后单同一 SKU 重复调用只落一行。</p>
 *
 * @author KC
 */
@Data
public class ReverseSettleCommand {

    /**
     * 交易单号
     */
    private String orderNo;
    /**
     * SKU 订单 ID (可空, 仅用于待结算行回溯展示)
     */
    private Long skuOrderId;
    /**
     * 供应商 ID (必填, 结算 job 按供应商分组)
     */
    private Long supplierId;
    /**
     * SPU ID (必填, 结算单明细按 SPU 聚合)
     */
    private Long spuId;
    /**
     * SKU ID (必填, 幂等键组成项)
     */
    private Long skuId;
    /**
     * 冲正数量 (可空, 缺省按 1)
     */
    private Integer skuCount;
    /**
     * 售后单 ID (必填, 幂等键)
     */
    private Long refundId;
    /**
     * 售后状态 (可空, 缺省按已完成)
     */
    private RefundEnum.State refundState;
    /**
     * 冲正金额 (必填, 正数, 单位分)
     */
    private Money reverseAmount;
    /**
     * 原结算单 ID (可空; 传入时生成的反向结算单据此回填 reverse_of_record_id)
     */
    private Long sourceSettleRecordId;
}
