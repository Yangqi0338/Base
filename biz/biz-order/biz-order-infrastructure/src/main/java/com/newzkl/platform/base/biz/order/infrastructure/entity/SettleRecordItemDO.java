package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import org.dromara.autotable.annotation.Index;

/**
 * 结算记录明细表
 *
 * <p>按"结算类型 × SPU"汇总: 商品/运费/售后冲正各占一类, SKU 级明细不再落 JSON,
 * 需要下钻时查 {@code settle_order_item}。金额字段可 SQL 汇总与对账。</p>
 *
 * @author fang
 */
@Data
@TableName(autoResultMap = true)
public class SettleRecordItemDO extends BaseDO {
    /**
     * 结算记录ID
     */
    @Index
    private Long settleRecordId;
    /**
     * 结算类型
     *
     * @ext 0 商品 / 1 运费 / 2 售后冲正
     */
    @Index
    private Integer settleSource;
    /**
     * SPU_ID
     */
    @Index
    private Long spuId;
    /**
     * spu名称
     */
    private String spuName;
    /**
     * spu图片
     */
    private String spuImg;
    /**
     * 件数
     */
    private Integer goodsNum;
    /**
     * 货款金额
     */
    private Money goodsAmount;
    /**
     * 运费金额
     */
    private Money freightAmount;
    /**
     * 售后冲正金额
     */
    private Money refundAmount;
    /**
     * 结算金额
     *
     * <p>商品行=货款; 运费行=运费; 冲正行=−冲正额; 明细合计恒等于单头 settleMoney</p>
     */
    private Money settleMoney;
}
