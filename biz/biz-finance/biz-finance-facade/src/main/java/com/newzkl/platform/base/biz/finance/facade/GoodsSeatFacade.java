package com.newzkl.platform.base.biz.finance.facade;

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
     * @param supplierId 供应商ID
     * @param spuCode SPU编码
     */
    void supplierSubmitSubGoodsSeat(Long supplierId, String spuCode);

    /**
     * SPU审核未通过或终止审核时返还1个商品位
     *
     * @param supplierId 供应商ID
     * @param spuCode SPU编码
     */
    void goodsAuditFailAddGoodsSeat(Long supplierId, String spuCode);

    /**
     * 渠道商使用样板店样式时扣减商品位(slug 71 useStyle 选品直接上架)
     *
     * <p>从渠道商商品位额度扣 num, 记一条 GOODS_POSITION_SUB 变动,
     * 以 {@code joinRecordKey=styleCode} 关联样式。额度不足抛 PARAM「剩余商品位不足，请充值」,
     * 调用方同事务整体回滚</p>
     *
     * @param channelId     渠道商账号ID
     * @param num           扣减数量(实际新增上架商品条数)
     * @param joinRecordKey 关联业务键(样式编码)
     */
    void channelSubGoodsSeat(Long channelId, Integer num, String joinRecordKey);
}
