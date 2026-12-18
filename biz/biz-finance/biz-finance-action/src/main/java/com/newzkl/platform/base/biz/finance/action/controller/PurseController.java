package com.newzkl.platform.base.biz.finance.action.controller;

import cn.hutool.core.lang.Opt;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.WithdrawDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.BatchAccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.BlockchainPackagePurchaseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.CciCoinWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.MemberPurseRechargeReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PlatformPurseUserQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseSummaryQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseTransferReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ServicePackagePurchaseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseComputingPackageReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.CciCoinWithdrawRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.TotalSupplierSettleDataRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PackagePurchaseRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PlatformPurseSummaryVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PlatformPurseUserVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.WithdrawAmountVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.facade.PayBaseResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 客户账户控制器
 *
 * @author KC
 */
@RestController
@RequestMapping("/purse")
@RequiredArgsConstructor
@FuncPermission("客户账户")
public class PurseController {

    private final AccountPurseDomain accountPurseDomain;
    private final WithdrawDomain withdrawDomain;
    private final GoodsSeatService goodsSeatService;
    private final CashPayService cashPayService;
    private final PackagePurchaseRecordDomain packagePurchaseRecordDomain;
    private final PurseService purseService;

    /**
     * 查询客户账户
     *
     * @param req 客户账户查询
     * @return 客户账户列表
     */
    @PostMapping("/queryAccountPurse")
    public PlatformResult<List<AccountPurseVO>> queryAccountPurse(@RequestBody @Valid AccountPurseQuery req) {
        if (!canQueryOtherAccount()) {
            req.setAccountId(SecurityUtils.getAccountId());
        }
        return PlatformResult.success(accountPurseDomain.queryAccountPurse(req));
    }

    /**
     * 平台钱包账户汇总
     *
     */
    @PostMapping("/queryPlatformPurseSummary")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<PlatformPurseSummaryVO> queryPlatformPurseSummary(@RequestBody @Valid PurseSummaryQuery req) {
        return PlatformResult.success(accountPurseDomain.queryPlatformPurseSummary(req.getPurseType()));
    }

    /**
     * 平台钱包用户列表
     *
     * <p>平台端余额账户/CCI 账户 tab 的用户明细 (分页): 累计结算金额=该用户已入账分佣合计,
     * 可提现金额=该科目账户余额</p>
     *
     * @param req 用户列表查询 (钱包科目 + 分页)
     * @return 平台钱包用户分页
     */
    @PostMapping("/queryPlatformPurseUserPage")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<PlatformPurseUserVO>> queryPlatformPurseUserPage(@RequestBody @Valid PlatformPurseUserQuery req) {
        return PlatformResult.success(accountPurseDomain.queryPlatformPurseUserPage(req));
    }

    /**
     * 查询采购金账户
     *
     * @param req 客户账户查询
     * @return 采购金账户
     */
    @PostMapping("/queryAccountPurchasePurse")
    public PlatformResult<AccountPurseVO> queryAccountPurchasePurse(@RequestBody AccountPurseQuery req) {
        req.setAccountId(SecurityUtils.getAccountId());
        req.setPurseType(PurseEnum.Type.PURCHASE);
        if (req.getAccountType() == null) {
            req.setAccountType(PurseEnum.User.getByRole(SecurityUtils.getIdentity()));
        }
        return PlatformResult.success(accountPurseDomain.queryAccountPurchasePurse(req));
    }

    /**
     * 批量查询客户收益
     *
     * @param query 批量客户账户查询
     * @return 批量收益列表
     */
    @PostMapping("/batchQueryAccountEarning")
    @ApiPending
    public PlatformResult<List<BatchQueryAccountPurseRes>> batchQueryAccountEarning(@RequestBody AccountPurseQuery query) {
        query.setPurseType(PurseEnum.Type.TOTAL);
        return PlatformResult.success(accountPurseDomain.batchQueryAccountEarning(query));
    }

    /**
     * 查询客户账户变动记录
     *
     * <p>数据隔离: 平台端与脉脉通渠道商端可跨账号查询, 其余端强制只查当前登录账户的记录, 入参 accountId 不生效</p>
     *
     * @param req 变动记录查询
     * @return 变动记录分页
     */
    @PostMapping("/queryAccountPurseAlterRecords")
    public PlatformResult<Page<AccountPurseAlterRecordVO>> queryAccountPurseAlterRecords(@RequestBody @Valid AccountPurseAlterRecordQuery req) {
        // 数据隔离: 平台端/脉脉通渠道商端可跨账号, 其余端强制只查当前登录账户, 入参 accountId 不生效
        if (!canQueryOtherAccount()) {
            req.setAccountId(SecurityUtils.getAccountId());
        }
        if (req.getAccountType() == null) {
            req.setAccountType(PurseEnum.User.getByRole(SecurityUtils.getIdentity()));
        }
        return PlatformResult.success(accountPurseDomain.queryAccountPurseAlterRecords(req));
    }

    /**
     * 查询套餐购买记录
     *
     * <p>数据隔离: 平台端与脉脉通渠道商端可按条件跨账号查询, 其余端强制只查当前登录账号,
     * 入参 accountId 不生效; 购买记录属于账号自身财务数据, 不受供应商权益门禁拦截</p>
     *
     * @param req 购买记录查询
     * @return 购买记录分页
     */
    @PostMapping("/queryPackagePurchaseRecords")
    public PlatformResult<Page<PackagePurchaseRecordVO>> queryPackagePurchaseRecords(
            @RequestBody @Valid PackagePurchaseRecordQuery req) {
        if (!canQueryOtherAccount()) {
            req.setAccountId(SecurityUtils.getAccountId());
        }
        if (req.getAccountType() == null) {
            req.setAccountType(PurseEnum.User.getByRole(SecurityUtils.getIdentity()));
        }
        return PlatformResult.success(packagePurchaseRecordDomain.queryPage(req));
    }

    /**
     * 查询供应商累计结算数据
     *
     * @return 供应商累计结算数据
     */
    @PostMapping("/querySupplierSettleData")
    public PlatformResult<TotalSupplierSettleDataRes> querySupplierSettleData() {
        return PlatformResult.success(accountPurseDomain.querySupplierSettleData());
    }

    /**
     * 查询提现金额
     *
     * @param req 客户账户查询 (未传 accountId 时取当前登录账号)
     * @return 提现金额
     */
    @PostMapping("/queryWithdrawAmount")
    public PlatformResult<WithdrawAmountVO> queryWithdrawAmount(@RequestBody AccountPurseQuery req) {
        Long accountId = Opt.ofNullable(req.getAccountId()).orElseGet(SecurityUtils::getAccountId);
        return PlatformResult.success(withdrawDomain.queryWithdrawAmount(SecurityUtils.getIdentity(), accountId));
    }

    /**
     * 是否可跨账号查询他人数据
     *
     * <p>平台端与脉脉通渠道商端放开跨账号查询, 其余端一律收敛到当前登录账号</p>
     *
     * @return true 表示放行入参 accountId
     */
    private static boolean canQueryOtherAccount() {
        AccountEnum.Client client = SecurityUtils.getClient();
        return client == AccountEnum.Client.ADMIN || client == AccountEnum.Client.MMT_CHANNEL;
    }

    /**
     * 动账查询的数据隔离与缺省客户类型
     *
     * <p>平台端与脉脉通渠道商端之外一律只查当前登录账号: 入参 accountId 不生效。客户类型未传时
     * 按登录角色兜底(平台身份在财务枚举里无对应值, 得到 null, 此时不拼 account_type 条件)</p>
     *
     * @param req 变动记录查询
     */
    private void fillAccountScope(AccountPurseAlterRecordQuery req) {
        if (!canQueryOtherAccount()) {
            req.setAccountId(SecurityUtils.getAccountId());
        }
        if (req.getAccountType() == null) {
            req.setAccountType(PurseEnum.User.getByRole(SecurityUtils.getIdentity()));
        }
    }

    /**
     * 查询动账明细
     *
     * <p>与 {@code /queryAccountPurseAlterRecords} 同源同实现, 差异仅在应用层数据隔离统一走
     * {@link #fillAccountScope}(平台端/脉脉通渠道商端可查指定账号, 其余端强制当前账号)</p>
     *
     * @param req 变动记录查询
     * @return 变动记录分页
     */
    @PostMapping("/accountMovementDetails")
    public PlatformResult<Page<AccountPurseAlterRecordVO>> accountMovementDetails(@RequestBody AccountPurseAlterRecordQuery req) {
        fillAccountScope(req);
        return PlatformResult.success(accountPurseDomain.queryAccountPurseAlterRecords(req));
    }

    /**
     * 查询渠道商提现记录
     *
     * <p>变动记录与提现申请(审核中)的 union all 分页, 未传 accountId 时按登录角色收敛</p>
     *
     * @param req 变动记录查询
     * @return 提现记录分页
     */
    @PostMapping("/queryChannelRollOutRecords")
    public PlatformResult<Page<AccountPurseAlterRecordVO>> queryChannelRollOutRecords(@RequestBody AccountPurseAlterRecordQuery req) {
        fillAccountScope(req);
        return PlatformResult.success(accountPurseDomain.queryChannelRollOutRecords(req));
    }

    /**
     * 供应商采购商品位
     *
     * <p>对齐渠道商购买流程: 选定套餐 (seatPackageId 非 0) 时按套餐数量与价格购买, 否则走自定义
     * 数量 (读供应商配置校验最小量与单价)。营销金支付即时结算, 微信/支付宝返回汇付拉起结果并落
     * 待付款记录。supplierId 取当前登录账号</p>
     *
     * @param req 采购入参
     * @return 支付结果 (营销金返 {@code BalancePayResult}, 三方返 {@code HuiFuPayRes})
     */
    @FuncPermission("供应商采购商品位")
    @PostMapping("/supplierPurchaseGoodsSeat")
    public PlatformResult<PayBaseResult> supplierPurchaseGoodsSeat(@RequestBody SupplierPurchaseGoodsSeatReq req) {
        req.setSupplierId(SecurityUtils.getAccountId());
        return PlatformResult.success(cashPayService.supplierPurchaseGoodsSeat(req));
    }

    /**
     * 平台赠送商品位
     *
     * <p>直接增加供应商商品位额度, 不扣任何余额</p>
     *
     * @param req 赠送入参
     * @return 空结果
     */
    @FuncPermission("平台赠送商品位")
    @PostMapping("/platformGiftGoodsSeat")
    public PlatformResult<Void> platformGiftGoodsSeat(@RequestBody SupplierPurchaseGoodsSeatReq req) {
        goodsSeatService.platformGiftGoodsSeat(req);
        return PlatformResult.success();
    }

    /**
     * 渠道商购买商品位
     *
     * <p>选定套餐 (seatPackageId 非 0) 时按套餐数量与价格购买, 否则走自定义数量 (读渠道配置校验最小量与单价)。
     * 采购金支付即时结算, 微信/支付宝返回汇付拉起结果并落待付款记录。channelId 取当前登录账号</p>
     *
     * <p>出参契约: {@code PayBaseResult} 多态 —— 采购金分支为 {@code BalancePayResult}
     * ({@code payState}/{@code operatorPayState}), 三方分支为 {@code HuiFuPayRes}
     * ({@code tradeNo}/{@code qrCode} 等), 前端按支付方式取对应字段</p>
     *
     * @param req 购买入参
     * @return 支付结果
     */
    @FuncPermission("渠道商购买商品位")
    @PostMapping("/channelPurchaseGoodsSeat")
    public PlatformResult<PayBaseResult> channelPurchaseGoodsSeat(@RequestBody ChannelPurchaseGoodsSeatReq req) {
        req.setChannelId(SecurityUtils.getAccountId());
        return PlatformResult.success(cashPayService.channelPurchaseGoodsSeat(req));
    }

    /**
     * 供应商购买区块链套餐
     *
     * <p>选定上链次数套餐 (packageId) 购买, 到账次数 = 基础次数 + 赠送次数。
     * 营销金支付即时结算, 微信/支付宝返回汇付拉起结果并落待付款记录。accountId 取当前登录账号</p>
     *
     * <p>出参契约: {@code PayBaseResult} 多态 —— 营销金分支为 {@code BalancePayResult},
     * 三方分支为 {@code HuiFuPayRes}, 前端按支付方式取对应字段</p>
     *
     * @param req 购买入参
     * @return 支付结果
     */
    @FuncPermission("供应商购买区块链套餐")
    @PostMapping("/supplierPurchaseBlockchainPackage")
    public PlatformResult<PayBaseResult> supplierPurchaseBlockchainPackage(@RequestBody BlockchainPackagePurchaseReq req) {
        req.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(cashPayService.supplierPurchaseBlockchainPackage(req));
    }

    /**
     * 渠道商购买区块链套餐
     *
     * <p>与供应商入口同构, 余额科目换采购金, 身份按登录态解析 (渠道商/脉脉通渠道商)。
     * accountId 取当前登录账号</p>
     *
     * @param req 购买入参
     * @return 支付结果
     */
    @FuncPermission("渠道商购买区块链套餐")
    @PostMapping("/channelPurchaseBlockchainPackage")
    public PlatformResult<PayBaseResult> channelPurchaseBlockchainPackage(@RequestBody BlockchainPackagePurchaseReq req) {
        req.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(cashPayService.channelPurchaseBlockchainPackage(req));
    }

    /**
     * 供应商购买算力套餐
     *
     * <p>一次购买固定 1 份套餐; 营销金余额 (payType=6) 单事务即时结算, 微信/支付宝/微信网页拉起汇付支付。
     * 套餐基础/赠送额度直接入算力账户, 不再按金额比例换算。supplierId 取当前登录账号</p>
     *
     * @param req 套餐ID + 支付方式
     * @return 支付结果 (营销金/免费返 {@code BalancePayResult}, 三方返 {@code HuiFuPayRes})
     */
    @FuncPermission("供应商充值算力")
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/supplierPurchaseComputingPackage")
    public PlatformResult<PayBaseResult> supplierPurchaseComputingPackage(
            @RequestBody SupplierPurchaseComputingPackageReq req) {
        req.setSupplierId(SecurityUtils.getAccountId());
        return PlatformResult.success(cashPayService.supplierPurchaseComputingPackage(req));
    }

    /**
     * 供应商购买服务套餐
     *
     * <p>一次购买固定 1 份套餐; 仅允许同等级续费, 不同等级直接拒绝。免费套餐或营销金支付即时完成,
     * 微信/支付宝/微信网页返回汇付拉起参数。supplierId 取当前登录账号</p>
     *
     * @param req 套餐ID + 支付方式
     * @return 支付结果 (免费/营销金返 {@code BalancePayResult}, 三方返 {@code HuiFuPayRes})
     */
    @FuncPermission("供应商购买服务套餐")
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/supplierPurchaseServicePackage")
    public PlatformResult<PayBaseResult> supplierPurchaseServicePackage(
            @RequestBody @Valid ServicePackagePurchaseReq req) {
        req.setSupplierId(SecurityUtils.getAccountId());
        return PlatformResult.success(cashPayService.supplierPurchaseServicePackage(req));
    }

    /**
     * 会员钱包平台充值
     *
     * @param req 会员钱包充值请求
     * @return 成功结果
     */
    @FuncPermission("会员钱包充值")
    @PostMapping("/platformRecharge")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Boolean> platformRecharge(@RequestBody @Valid MemberPurseRechargeReq req) {
        purseService.platformRecharge(req);
        return PlatformResult.success();
    }

    /**
     * 会员钱包转赠给指定会员 (余额/CCI)
     *
     * <p>转出方取当前登录会员; 校验对应科目转赠开关开启、对方为 C 端会员账户且转出方余额充足后,
     * 同事务完成转出方出账与对方入账; 同幂等键重复提交跳过。金额单位为分</p>
     *
     * @param req 转赠入参 (转赠科目 + 对方会员账号ID + 转赠金额 + 幂等键)
     * @return 空结果
     */
    @PostMapping("/transfer")
    @RoleLimit(client = AccountEnum.Client.USER)
    public PlatformResult<Void> transfer(@RequestBody @Valid PurseTransferReq req) {
        purseService.transfer(req);
        return PlatformResult.success();
    }

    /**
     * CCI 币提现到金豆
     *
     * <p>提现方取当前登录会员: 校验 CCI币提现开关开启、CCI币余额充足后, 按资金池单价换算
     * 并扣手续费入金豆余额; 资金池回写与钱包动账同事务, 同幂等键重复提交跳过。数量单位为枚</p>
     *
     * @param req 提现入参 (提现数量 + 幂等键)
     * @return 提现结果 (数量/单价/金额/手续费/到账金额/新单价), 重复提交 data 为空
     */
    @PostMapping("/cciCoinWithdraw")
    @RoleLimit(client = AccountEnum.Client.USER)
    public PlatformResult<CciCoinWithdrawRes> cciCoinWithdraw(@RequestBody @Valid CciCoinWithdrawReq req) {
        return PlatformResult.success(purseService.cciCoinWithdraw(req));
    }
}
