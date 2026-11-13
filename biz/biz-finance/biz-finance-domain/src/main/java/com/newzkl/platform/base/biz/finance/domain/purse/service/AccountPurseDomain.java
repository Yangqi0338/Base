package com.newzkl.platform.base.biz.finance.domain.purse.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.TotalSupplierSettleDataRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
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
     * 按购买请求号去重统计套餐购买次数
     *
     * <p>同一笔购买的额度流水共用 joinRecordKey, 一笔购买只计一次</p>
     *
     * @param accountId   账号ID
     * @param accountType 客户类型
     * @param packageIds  套餐ID集合
     * @return 已购次数
     */
    long countPackagePurchases(Long accountId, PurseEnum.User accountType, List<Long> packageIds);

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
}
