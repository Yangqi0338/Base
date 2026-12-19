package com.newzkl.platform.base.biz.finance.facade;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.facade.model.AccountAlterRecordRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountAlterRecordRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelBalanceSyncRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.InitFinanceReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseUserRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseUserRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBizNoRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseRechargeWithTermRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.SupplierPromiseRpcReq;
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
     * 为租户关联的渠道账号初始化零余额渠道采购金科目。
     *
     * @param req 渠道账号 ID、名称和资金账户类型
     */
    void initChannelPurchasePurse(InitFinanceReq req);

    /**
     * 供应商保证金账户充值
     *
     * <p>保证金审核通过后给供应商保证金账户增额并同步记录保证金充值动账。
     * 供 plugin-audit 保证金审核编排跨域调用</p>
     *
     * @param req 保证金动账入参(供应商账号ID + 充值金额)
     */
    void promiseRecharge(SupplierPromiseRpcReq req);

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
     * 供 plugin-openapi 开放接口跨域调用</p>
     *
     * @param req 同步入参(渠道商账号ID + 同步金额)
     */
    void channelBalanceSync(ChannelBalanceSyncRpcReq req);

    /**
     * 保证金超出部分退回收益账户
     *
     * <p>供应商保证金账户余额超过入驻要求的部分, 可退回收益账户供提现。
     * 当前未实现: 退回阈值与触发时机待产品定稿, 调用即抛异常, 不做静默成功</p>
     *
     * @param req 保证金动账入参(供应商账号ID + 退回金额)
     */
    void refundOverDeposit(SupplierPromiseRpcReq req);

    /**
     * 查询账户三方钱包信息
     *
     * @param query 查询入参(账户ID)
     * @return 三方钱包信息, 无记录时为空对象
     */
    AccountTripartitePurseRpcVO queryAccountTripartitePurse(AccountTripartitePurseRpcQuery query);

    /**
     * 查询账户钱包余额快照
     *
     * <p>按账户与身份查其名下钱包科目余额; 科目列表为空时返回该账户全部科目。
     * 金额单位为元, {amount} 为当前余额, {totalAmount} 为累计额度</p>
     *
     * @return 钱包余额快照列表(账户或身份非法时为全空科目返回空列表)
     */
    List<PurseBalanceRpcVO> queryAccountPurse(AccountPurseRpcQuery req);

    /**
     * 钱包出账扣减
     *
     * <p>按账户+身份+科目原子扣减余额并落一条出账变动记录，由科目的余额规则决定是否允许透支。
     * 渠道采购金的同单同金额重试沿用原结果，金额不同则返回业务错误。
     * 供跨域 AI 任务等先扣后调的消费场景复用, 不承载任何业务状态的流转</p>
     *
     * @param req 动账入参(账户/身份/科目/金额/类型/业务单号)
     */
    void purseDeduct(PurseAlterRpcReq req);

    /**
     * 钱包失败返还
     *
     * <p>把先前出账的金额无痕退回原科目并落一条返还变动记录, 不计入累计额度。
     * 返回额一律取调用方冻结快照, 不重读实时定价</p>
     *
     * @param req 动账入参(账户/身份/科目/退还额/类型/业务单号)
     */
    void purseRefund(PurseAlterRpcReq req);

    /**
     * 钱包收益入账
     *
     * <p>按账户+身份+科目原子增加余额并落一条入账变动记录, 计入累计额度 (真实收益, 非返还)。
     * 供跨域分佣奖励等收益发放场景调用。幂等: 同业务单号同类型的入账只入账一次,
     * 重复触发跳过并记日志, 兜住消费者重试与人工补单</p>
     *
     * @param req 动账入参(账户/身份/科目/金额/类型/业务单号)
     */
    void purseAdd(PurseAlterRpcReq req);

    /**
     * 钱包限时充值
     *
     * <p>按账户+身份+科目原子增加余额并落一条入账变动记录, 支持限时金额。
     * 供跨域套餐购买等赠送额度场景调用, 通过 {@code expireTime} 指定过期时间</p>
     *
     * @param req 充值入参(账户/身份/科目/金额/类型/业务单号/过期时间)
     */
    void purseRechargeWithTerm(PurseRechargeWithTermRpcReq req);

    /**
     * 钱包金额冻结
     *
     * <p>组合支付拉起支付时把 CCI/余额部分从可用余额划入冻结列, 总额不变, 落一条冻结变动记录。
     * 支付成功走 {@link #purseDeductFrozen} 扣减冻结真实出账, 取消/支付超时走 {@link #purseUnfreeze} 解冻返还。
     * 幂等: 同业务单号同类型重复冻结抛重复请求异常</p>
     *
     * @param req 冻结入参(账户/身份/科目/冻结额/冻结语义类型/业务单号)
     */
    void purseFreeze(PurseAlterRpcReq req);

    /**
     * 钱包扣减冻结
     *
     * <p>支付回调成功后把先前冻结的金额真实出账 (frozenAmount 直接扣减, 计入总账户科目连带扣 TOTAL 行),
     * 落一条出账变动记录。幂等: 同业务单号同类型重复扣减抛重复请求异常</p>
     *
     * @param req 扣冻结入参(账户/身份/科目/扣减额/出账语义类型/业务单号)
     */
    void purseDeductFrozen(PurseAlterRpcReq req);

    /**
     * 钱包解冻返还
     *
     * <p>订单取消/支付超时关单后把冻结金额划回可用余额, 总额不变, 落一条解冻变动记录。
     * 幂等: 同业务单号同类型重复解冻跳过并记日志</p>
     *
     * @param req 解冻入参(账户/身份/科目/解冻额/解冻语义类型/业务单号)
     */
    void purseUnfreeze(PurseAlterRpcReq req);

    /**
     * 钱包按业务单号返还组合支付扣款
     *
     * <p>汇付支付失败 (订单取消/支付超时关单) 后按业务单号反查组合支付扣款流水并逐笔返还入账,
     * 无扣款流水时静默返回 (普通支付单无扣款, 天然兼容)。
     * 幂等: 已返还的科目重复触发跳过并记日志</p>
     *
     * @param req 返还查询入参(业务单号)
     */
    void purseRefundByBizNo(PurseBizNoRpcQuery req);


    /**
     * 全量账户钱包科目汇总
     *
     * <p>按科目汇总全部账户的 amount 与 total_amount, 支持采购金/商品席位/结算账户；
     * 商品席位附带渠道配置的单席费用</p>
     *
     * @param query 汇总查询
     * @return 汇总结果
     */
    PurseAggregateRpcVO queryPurseAggregate(PurseAggregateRpcQuery query);

    /**
     * 全量账户动账记录分页
     *
     * <p>不限定账号与客户类型, 按科目分页并回填账户名称</p>
     *
     * @param query 动账记录查询
     * @return 动账记录分页
     */
    Page<AccountAlterRecordRpcVO> queryAccountAlterRecordPage(AccountAlterRecordRpcQuery query);

    /**
     * 余额与 CCI币账户用户列表分页
     *
     * <p>按科目查询全部账户, 支持会员ID与昵称筛选, 回填账号资料及已发放奖励金额</p>
     *
     * @param query 用户列表查询
     * @return 用户列表分页
     */
    Page<PurseUserRpcVO> queryPurseUserPage(PurseUserRpcQuery query);

}
