package com.newzkl.platform.base.biz.finance.facade;


import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.InitFinanceReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;

import java.util.List;

/**
 * @author niu
 * @description: 账户财务配置
 * @date 2024/1/22 14:49
 */
public interface PurseFacade {

    /**
     * 初始化账户钱包
     *
     * @param req 初始化入参
     */
    void initFinance(InitFinanceReq req);

    /**
     * 供应商保证金账户充值
     *
     * <p>保证金审核通过后给供应商保证金账户增额并落一条保证金充值动账记录, 增额与流水落库一体。
     * 供 plugin-audit 保证金审核编排跨域调用</p>
     *
     * @param supplierId 供应商账号ID
     * @param amount     充值金额
     */
    void promiseRecharge(Long supplierId, Money amount);

    /**
     * 查供应商是否跳过保证金审核
     *
     * <p>读供应商全局配置 skipPromiseAudit。跳过则供应商提交保证金流水即视为审核通过直接入账</p>
     *
     * @return true 跳过人工审核
     */
    boolean skipPromiseAudit();

    /**
     * 渠道商下游充值金额同步
     *
     * <p>给渠道商采购金账户增额并落一条下游同步动账记录, 同时按累计充值额刷新渠道服务费档位。
     * 供 plugin-openapi 开放接口跨域调用, 对等旧 {@code IAccountPurseApi.channelSyncByDownStream}</p>
     *
     * @param accountId 渠道商账号ID
     * @param amount    同步金额
     */
    void channelBalanceSync(Long accountId, Money amount);

    /**
     * 保证金超出部分退回收益账户
     *
     * <p>供应商保证金账户余额超过入驻要求的部分, 可退回收益账户供提现。
     * 当前未实现: 退回阈值与触发时机待产品定稿, 调用即抛异常, 不做静默成功</p>
     *
     * @param supplierId 供应商账号ID
     * @param amount     退回金额
     */
    void refundOverDeposit(Long supplierId, Money amount);
    AccountTripartitePurseRpcVO queryAccountTripartitePurse(Long accountId);

    /**
     * 查询账户钱包余额快照
     *
     * <p>按账户与身份查其名下钱包科目余额; 科目列表为空时返回该账户全部科目。
     * 金额为 Money(元), {amount} 为当前余额, {totalAmount} 为累计额度</p>
     *
     * @return 钱包余额快照列表(账户或身份非法时为全空科目返回空列表)
     */
    List<PurseBalanceRpcVO> queryAccountPurse(AccountPurseRpcQuery req);

    /**
     * 钱包科目出账扣减
     *
     * <p>按余额条件原子扣减指定科目并落一条动账记录, 余额不足抛业务异常不落账。
     * 科目不存在时自动补建零余额科目(覆盖存量账户); 同幂等键同类型动账已存在时拒绝</p>
     *
     * @param req 钱包动账请求(账号 / 客户类型 / 科目 / 金额 / 动账类型 / 幂等键)
     */
    void purseSubAmount(PurseAlterRpcReq req);

    /**
     * 钱包科目入账
     *
     * <p>指定科目增额并计累计额度, 落一条动账记录; 科目不存在时自动补建。
     * 同幂等键同类型动账已存在时拒绝</p>
     *
     * @param req 钱包动账请求(账号 / 客户类型 / 科目 / 金额 / 动账类型 / 幂等键)
     */
    void purseAddAmount(PurseAlterRpcReq req);

    /**
     * 钱包科目返还入账
     *
     * <p>指定科目增额不计累计额度(返还原账口径), 落一条动账记录; 科目不存在时自动补建。
     * 同幂等键同类型动账已存在时幂等跳过, 不重复入账</p>
     *
     * @param req 钱包动账请求(账号 / 客户类型 / 科目 / 金额 / 动账类型 / 幂等键)
     */
    void purseRefundAddAmount(PurseAlterRpcReq req);

}
