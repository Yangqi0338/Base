package com.newzkl.platform.base.biz.finance.facade;

import com.newzkl.platform.base.biz.finance.facade.model.ChannelGoodsSeatRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.SupplierGoodsSeatRpcReq;

/**
 * 商品位对外契约
 *
 * <p>供plugin-audit跨域调用，扣减/返还供应商SPU审核的商品位。
 * 变动记录以 {@code joinRecordKey=spuCode} 关联商品 —— 关联数据保留,
 * 但账户流水只认字符串业务键, 不认跨域数值主键</p>
 *
 * @author KC
 */
public interface GoodsSeatFacade {

    /**
     * 供应商提交SPU审核时扣减1个商品位
     *
     * @param req 商品位变动入参(供应商ID + SPU编码)
     */
    void supplierSubmitSubGoodsSeat(SupplierGoodsSeatRpcReq req);

    /**
     * SPU审核未通过或终止审核时返还1个商品位
     *
     * @param req 商品位变动入参(供应商ID + SPU编码)
     */
    void goodsAuditFailAddGoodsSeat(SupplierGoodsSeatRpcReq req);

    /**
     * 渠道商使用样板店样式时扣减商品位(slug 71 useStyle 选品直接上架)
     *
     * <p>从渠道商商品位额度扣 num, 记一条 GOODS_POSITION_SUB 变动,
     * 以 {@code joinRecordKey=styleCode} 关联样式。额度不足抛 PARAM「剩余商品位不足，请充值」,
     * 调用方同事务整体回滚</p>
     *
     * @param req 扣减入参(渠道商账号ID + 扣减数量 + 关联业务键)
     */
    void channelSubGoodsSeat(ChannelGoodsSeatRpcReq req);

    /**
     * 渠道商商品下架时返还商品位
     *
     * <p>与 {@link #channelSubGoodsSeat} 成对: 向渠道商商品位额度加回 num, 记一条
     * {@code GOODS_POSITION_ADD}(商品下架返还商品位) 变动, 以 {@code joinRecordKey=铺货行主键}
     * 关联同一条铺货记录, 上架扣位与下架返位可按该业务键对账。
     * 返还无额度上限校验, {@code num} 为空或不大于0时直接忽略</p>
     *
     * @param req 返还入参(渠道商账号ID + 返还数量 + 关联业务键)
     */
    void channelAddGoodsSeat(ChannelGoodsSeatRpcReq req);
}
