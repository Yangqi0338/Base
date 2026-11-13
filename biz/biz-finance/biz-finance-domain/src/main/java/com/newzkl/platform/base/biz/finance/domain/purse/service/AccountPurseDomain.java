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
     * 套餐充值: 同时充值基础金额 + 限时赠送金额
     *
     * <p>用于 VirtualPackage 购买场景: 基础额度立即到账永久有效,
     * 赠送额度按配置有效期计入限时余额。</p>
     *
     * @param accountId 账户ID
     * @param accountType 账户类型
     * @param purseType 钱包类型
     * @param baseAmount 基础金额 (永久有效)
     * @param giftAmount 赠送金额 (限时有效)
     * @param validityHours 赠送金额有效期小时数 (null = 永久, 走基础充值)
     * @param alterType 变动类型
     * @param joinRecordKey 关联业务键
     * @param remark 备注
     */
    void rechargeWithGift(Long accountId, PurseEnum.User accountType, PurseEnum.Type purseType,
                          Money baseAmount, Money giftAmount, Integer validityHours,
                          PurseEnum.AlterType alterType, String joinRecordKey, String remark);
}
