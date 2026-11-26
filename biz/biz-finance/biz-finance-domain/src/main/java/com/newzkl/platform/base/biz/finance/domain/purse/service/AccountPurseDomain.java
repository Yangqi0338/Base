package com.newzkl.platform.base.biz.finance.domain.purse.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.TotalSupplierSettleDataRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PlatformPurseSummaryVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PlatformPurseUserVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.WithdrawAmountVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author niu
 * @description: 客户账户服务接口
 * @date 2023/12/18 14:56
 */
public interface AccountPurseDomain {


    /**
     * 添加客户账户
     *
     * @param req
     */
    void addAccountPurse(List<AddAccountPurseReq> req);


    /**
     * 查询客户账户
     *
     * @param req
     * @return
     */
    List<AccountPurseVO> queryAccountPurse(AccountPurseQuery req);

    /**
     * 平台钱包账户汇总
     *
     * <p>平台端余额账户/CCI 账户 tab 顶部合计: 账户总额 = account_purse 该科目全部用户
     * amount 合计, 待入账金额 = account_purse_alter_record 该科目全部用户 amount 合计;
     * 科目仅支持余额(15)/CCI(14), 其余拒绝</p>
     *
     * @param purseType 钱包科目
     * @return 汇总出参 (科目/账户总额/待入账金额)
     */
    PlatformPurseSummaryVO queryPlatformPurseSummary(PurseEnum.Type purseType);

    /**
     * 平台钱包用户列表 (分页)
     *
     * <p>平台端余额账户/CCI 账户 tab 的用户明细: 按科目分页查开户账户 (开户时间倒序), 每行回填
     * 累计结算金额 (已入账分佣按账号分组合计, 无记录缺省 0) 与昵称/头像 (跨域批量取账号资料,
     * 资料查询失败降级为不带昵称); 科目仅支持余额(15)/CCI(14), 其余拒绝</p>
     *
     * @param req 用户列表查询 (钱包科目 + 分页)
     * @return 平台钱包用户分页
     */
    Page<PlatformPurseUserVO> queryPlatformPurseUserPage(PlatformPurseUserQuery req);

    /**
     * 查询客户采购金账户
     *
     * @param req
     * @return
     */
    AccountPurseVO queryAccountPurchasePurse(AccountPurseQuery req);

    /**
     * 批量查询客户收益
     *
     * @param query
     * @return
     */
    List<BatchQueryAccountPurseRes> batchQueryAccountEarning(AccountPurseQuery query);

    /**
     * 增加账户金额 + 变动记录
     * @param reqs 账户变动记录修改
     */
    void addAmount(AccountPurseAlterRecordReq... reqs);

    /**
     * 退回增加金额 + 变动记录
     * 先减再加
     * @param reqs 账户变动记录修改
     */
    void refundAddAmount(AccountPurseAlterRecordReq... reqs);

    /**
     * 减少账户金额 + 变动记录
     * 按配置检查余额
     * @param reqs 账户变动记录修改
     * @return
     */
    void subAmount(AccountPurseAlterRecordReq... reqs);


    /**
     * 减少账户金额 + 变动记录
     * 按配置检查余额
     * @param reqs 账户变动记录修改
     * @return
     */
    void subAmount(boolean exception, AccountPurseAlterRecordReq... reqs);

    /**
     * 回滚账户金额 + 变动记录
     * 先加再减
     * 强制检查余额
     * @param reqs 账户变动记录修改
     */
    void rollbackAmount(AccountPurseAlterRecordReq... reqs);

    /**
     * 保存客户账户变动记录
     *
     * @param accountPurseAlterRecords
     */
    void saveAccountPurseAlterRecord(List<AccountPurseAlterRecordVO> accountPurseAlterRecords);

    /**
     * 分页查询客户账户变动记录
     *
     * <p>出参是分页对象, 前端读 {@code records}/{@code total}/{@code current}/{@code size}。
     * 内部只需要数据行的调用方自行 {@code getRecords()}</p>
     *
     * @param req 变动记录查询
     * @return 变动记录分页
     */
    Page<AccountPurseAlterRecordVO> queryAccountPurseAlterRecords(AccountPurseAlterRecordQuery req);

    /**
     * 查询渠道商提现记录
     *
     * <p>变动记录与提现申请(审核中)的 union all 分页, 出参读 {@code records}/{@code total}</p>
     *
     * @param req 变动记录查询
     * @return 提现记录分页
     */
    Page<AccountPurseAlterRecordVO> queryChannelRollOutRecords(AccountPurseAlterRecordQuery req);

    /**
     * 查询客户账户变动记录
     *
     * @param req
     * @return
     */
    AccountPurseAlterRecordVO queryMaxAmount(AccountPurseAlterRecordQuery req);

    /**
     * 查询供应商累计结算数据
     *
     * @return
     */
    TotalSupplierSettleDataRes querySupplierSettleData();

    /**
     * 清理所有钱包账户中已过期的限时余额
     *
     * <p>扫描所有账户的 {@code expireTime <= now} 记录,
     * 从 {@code ext.expireTimes} 移除过期项并扣减 {@code termAmount}/{@code amount}。</p>
     *
     * @return 清理的账户数
     */
    int cleanExpiredTermAmount();

    /**
     * 增加账户金额 + 变动记录 (支持限时金额)
     *
     * <p>在 {@link #addAmount} 基础上支持限时金额充值,
     * 通过 {@code req.expire} 字段指定限时。用于套餐购买等赠送额度场景。</p>
     *
     * @param reqs 账户变动记录, 可携带 {@code expire} 字段
     */
    void addAmountWithTerm(AccountPurseAlterRecordReq... reqs);

    /**
     * 冻结账户金额 + 变动记录
     *
     * <p>组合支付冻结: {@code amount} 划入 {@code frozenAmount}, 总额不变;
     * 余额不足或账户不存在抛 {@code BusinessException} 并回滚。
     * 流水 {@code alterType} 由调用方传冻结语义类型 (如 {@code CCI_ORDER_PAY_FROZEN}),
     * {@code joinRecordKey} 传业务单号 (如订单号) 供幂等查重</p>
     *
     * @param reqs 动账明细, 每条必带 accountId / accountType / purseType
     * @throws IllegalArgumentException 任一明细缺作用域三要素时抛出
     * @throws BusinessException       任一明细冻结失败 (账户不存在或余额不足) 时抛出并回滚
     */
    void freezeAmount(AccountPurseAlterRecordReq... reqs);

    /**
     * 扣减冻结账户金额 + 变动记录
     *
     * <p>支付回调成功后对已冻结金额真实出账: {@code frozenAmount} 直接扣减,
     * 计入总账户的科目连带扣 TOTAL 行余额, {@code totalAmount} 累计入账口径不动;
     * 冻结额不足或账户不存在抛 {@code BusinessException} 并回滚</p>
     *
     * @param reqs 动账明细, 每条必带 accountId / accountType / purseType
     * @throws IllegalArgumentException 任一明细缺作用域三要素时抛出
     * @throws BusinessException       任一明细扣冻结失败 (账户不存在或冻结额不足) 时抛出并回滚
     */
    void subFrozenAmount(AccountPurseAlterRecordReq... reqs);

    /**
     * 解冻账户金额 + 变动记录
     *
     * <p>订单取消/支付超时关单后把冻结金额划回 {@code amount}, 总额不变;
     * 冻结额不足或账户不存在抛 {@code BusinessException} 并回滚</p>
     *
     * @param reqs 动账明细, 每条必带 accountId / accountType / purseType
     * @throws IllegalArgumentException 任一明细缺作用域三要素时抛出
     * @throws BusinessException       任一明细解冻失败 (账户不存在或冻结额不足) 时抛出并回滚
     */
    void unfreezeAmount(AccountPurseAlterRecordReq... reqs);

    /**
     * 按业务单号返还组合支付扣款
     *
     * <p>汇付支付失败 (订单取消/支付超时关单) 后按 {@code joinRecordKey=bizNo} 反查 CCI/余额扣款流水,
     * 逐条按配对的返还类型 ({@code CCI_ORDER_PAY_REFUND} / {@code BALANCE_PAY_REFUND}) 入账返还;
     * 已有同业务单号返还流水的科目幂等跳过, 无扣款流水时静默返回 (普通支付单无扣款, 天然兼容)</p>
     *
     * @param bizNo 业务单号 (订单号)
     */
    void refundByBizNo(String bizNo);
}
