package com.newzkl.platform.base.biz.finance.application.purse.service;

import com.newzkl.platform.base.biz.finance.model.pay.res.GoodsSeatOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

/**
 * 商品位应用服务
 *
 * <p>合并原 {@code GoodsSeatDomain}(domain 层, 上移) + {@code GoodsSeatSupplierService} /
 * {@code GoodsSeatChannelService}(application 层编排): 席位购买/赠送/审核扣还本质是
 * 「定价编排 + 账户动账 + 流水记录」一体, 无领域不变量可守, 不宜再按角色拆三服务。
 * 动账统一复用 {@code AccountPurseDomain}(其 doPurseAmount 把金额操作与变动记录合并为一步),
 * 不再直调 Repository 手工拼记录</p>
 *
 * @author KC
 */
public interface GoodsSeatService {

    /**
     * 供应商采购商品位 (编排)
     *
     * <p>选定套餐按套餐数量与价格, 自定义数量按供应商配置校验最小量与单价。
     * 营销金支付: 落支付单拿 tradeNo 作关联键 → 扣营销金 + 加商品位额度 + 记变动;
     * 微信/支付宝: 拉起三方支付, 回调侧 {@link #channelPurchaseGoodsSeat} 加额度</p>
     *
     * @param req 采购入参 (supplierId / payType / seatPackageId / purchaseNum)
     * @return 支付结果 (营销金返 {@code BalancePayResult}, 三方返 {@code HuiFuPayRes})
     */
    OrderPayReq supplierPurchaseGoodsSeat(SupplierPurchaseGoodsSeatReq req);

    /**
     * 渠道商购买商品位 (编排)
     *
     * <p>选定套餐按套餐数量与价格, 自定义数量按渠道配置校验最小量与单价。
     * 采购金支付: 落支付单拿关联键 → 扣采购金 + 加商品位额度 + 记变动;
     * 微信/支付宝: 拉起三方支付, 回调侧 {@link #channelPurchaseGoodsSeat} 加额度</p>
     *
     * @param req 购买入参 (channelId / payType / seatPackageId / purchaseNum)
     * @return 支付结果
     */
    OrderPayReq channelPurchaseGoodsSeat(ChannelPurchaseGoodsSeatReq req);

    /**
     * 平台赠送商品位
     *
     * <p>直接增加供应商商品位额度, 不扣任何余额, 记一条赠送变动</p>
     *
     * @param req 赠送入参 (supplierId / purchaseNum)
     */
    void platformGiftGoodsSeat(SupplierPurchaseGoodsSeatReq req);

    /**
     * 供应商提交SPU审核时扣减1个商品位
     *
     * <p>从供应商商品位额度扣1, 记一条SUPPLIER_GOODS_POSITION_SUB变动,
     * 以 spuCode 入 joinRecordKey 关联商品。用于SPU提交审核流程(plugin-audit调用)</p>
     *
     * @param supplierId 供应商ID
     * @param spuCode SPU编码 (记入变动记录 joinRecordKey)
     */
    void supplierSubmitSubGoodsSeat(Long supplierId, String spuCode);

    /**
     * SPU审核未通过或终止审核时返还1个商品位
     *
     * <p>向供应商商品位额度加1, 记一条SUPPLIER_GOODS_POSITION_ADD变动,
     * 与 {@link #supplierSubmitSubGoodsSeat} 成对 (同 spuCode 关联, 可对账)</p>
     *
     * @param supplierId 供应商ID
     * @param spuCode SPU编码 (记入变动记录 joinRecordKey)
     */
    void goodsAuditFailAddGoodsSeat(Long supplierId, String spuCode);

    /**
     * 渠道商购买商品位动账 (支付回调用)
     *
     * <p>PURCHASE 模式扣渠道商采购金(余额不足返回 false)后加商品位额度;
     * 三方支付模式不扣采购金只加额度。记对应变动, joinRecordKey 关联支付单号</p>
     *
     * @param channelId 渠道商ID
     * @param purchaseNum 购买数量
     * @param totalFee 总价
     * @param payMode 支付方式 (PURCHASE=采购金即时扣, 其他=三方支付已扣)
     * @param identity 身份 (区分渠道商/脉脉通渠道商)
     * @param joinRecordKey 关联支付单号 tradeNo
     * @return 扣减成功返回 true
     */
    Boolean channelPurchaseGoodsSeat(Long channelId, Integer purchaseNum, Money totalFee,
                                     PaymentEnum.PayType payMode, AccountEnum.Identity identity,
                                     String joinRecordKey);

    /**
     * 三方支付回调按套餐快照加商品位额度
     *
     * <p>按快照中的基础/赠送额度分别记 PACKAGE_BUY / PACKAGE_GIFT 流水,
     * 共用支付单号; 不依赖套餐目录当前配置</p>
     *
     * @param accountId     账号ID
     * @param identity      支付单身份
     * @param orderInfo     套餐购买快照
     * @param joinRecordKey 关联支付单号
     */
    void addSeatPackageQuota(Long accountId, AccountEnum.Identity identity, GoodsSeatOrderInfo orderInfo,
                             String joinRecordKey);

    /**
     * 渠道商使用样板店样式时扣减商品位 (选品直接上架)
     *
     * <p>从渠道商商品位额度扣 num, 记一条 GOODS_POSITION_SUB 变动, joinRecordKey 关联样式编码;
     * 额度不足抛 PARAM「剩余商品位不足，请充值」</p>
     *
     * @param user
     * @param channelId     渠道商账号ID
     * @param num           扣减数量(实际新增上架商品条数)
     * @param joinRecordKey 关联业务键(样式编码)
     */
    void channelSubGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey);

    /**
     * 渠道商商品下架时返还商品位
     *
     * <p>与 {@link #channelSubGoodsSeat} 成对: 向渠道商商品位额度加回 num, 记一条
     * {@code GOODS_POSITION_ADD}(商品下架返还商品位) 变动, joinRecordKey 关联铺货行主键;
     * 上架扣位与下架返位可按同一业务键对账。返还无额度上限校验,
     * num 为空或不大于0时直接忽略(不落无意义流水)</p>
     *
     * @param user
     * @param channelId     渠道商账号ID
     * @param num           返还数量(实际下架商品条数)
     * @param joinRecordKey 关联业务键(铺货行主键)
     */
    void channelAddGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey);
}
