package com.newzkl.platform.base.biz.finance.domain.adapt.repository;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;

import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseUserPageQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.TermAmountVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

import java.util.List;

/**
 * @author niu
 * @description: 客户账号数据服务
 * @date 2023/12/18 15:36
 */
public interface AccountPurseRepository {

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
     * 查询采购金账户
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
     * 添加三方账户
     *
     * @param accountTripartitePurse
     */
    void addAccountTripartitePurse(AccountTripartitePurseVO accountTripartitePurse);

    /**
     * 查询三方账户
     * @param accountId
     * @return
     */
    AccountTripartitePurseVO queryAccountTripartitePurse(Long accountId);

    /**
     * 分页查询三方账户
     *
     * @param query 查询条件
     * @return 三方账户分页
     */
    Page<AccountTripartitePurseVO> queryAccountTripartitePursePage(AccountTripartitePurseQuery query);

    /**
     * 列表查询三方账户
     *
     * @param query 查询条件
     * @return 三方账户列表, 无记录返回空集合
     */
    List<AccountTripartitePurseVO> queryAccountTripartitePurseList(AccountTripartitePurseQuery query);

    /**
     * 清除会员默认银行卡标记
     *
     * @param accountId 会员账号id
     * @return 影响行数, 无默认卡为 0
     */
    int clearBankCardDefault(Long accountId);

    /**
     * 标记默认银行卡
     *
     * @param accountId 会员账号id
     * @param bankNo    银行卡号
     * @return 影响行数, 卡不存在或已解绑为 0
     */
    int markBankCardDefault(Long accountId, String bankNo);

    /**
     * 增加客户账户金额
     *
     * @param query 查询账户对象
     * @param amount      金额
     * @param isAddTotal  是否增加总消费
     * @param type 账号类型
     */
    int addAccountPurseAmount(AccountPurseQuery query, Money amount, boolean isAddTotal, PurseEnum.Type type, TermAmountVO expire);

    /**
     * 增加客户账户金额
     * @param query 查询账户对象
     * @param amount      金额
     * @param isSubTotal  是否扣减总消费 备注：一些客户多个账户，但多账户不同的逻辑，并非全部为收益账户
     * @param type 账号类型
     * @return
     */
    int subAccountPurseAmount(AccountPurseQuery query, Money amount, boolean isSubTotal, PurseEnum.Type type);

    /**
     * 冻结科目金额
     *
     * <p>从 {@code amount} 划入 {@code frozenAmount}, 总额不变, TOTAL 行不参与;
     * WHERE 守卫可用余额不小于冻结额, 命中行数为 0 表示账户不存在或余额不足</p>
     *
     * @param query 查询账户对象
     * @param amount 冻结金额
     * @param type 钱包科目
     * @return 命中行数
     */
    int freezeAccountPurseAmount(AccountPurseQuery query, Money amount, PurseEnum.Type type);

    /**
     * 扣减冻结科目金额
     *
     * <p>冻结额真实出账: {@code frozenAmount} 直接扣减 (真实消费, totalAmount 累计入账口径不动,
     * 与 {@link #subAccountPurseAmount} 出账口径一致); 计入总账户的科目连带扣 TOTAL 行余额;
     * WHERE 守卫冻结额不小于扣减额</p>
     *
     * @param query 查询账户对象
     * @param amount 扣减金额
     * @param type 钱包科目
     * @return 命中行数 (科目行 + 计入总账户时的 TOTAL 行)
     */
    int subFrozenAccountPurseAmount(AccountPurseQuery query, Money amount, PurseEnum.Type type);

    /**
     * 解冻科目金额
     *
     * <p>冻结额划回 {@code amount}, 总额不变, TOTAL 行不参与;
     * WHERE 守卫冻结额不小于解冻额</p>
     *
     * @param query 查询账户对象
     * @param amount 解冻金额
     * @param type 钱包科目
     * @return 命中行数
     */
    int unfreezeAccountPurseAmount(AccountPurseQuery query, Money amount, PurseEnum.Type type);

    /**
     * 保存客户账户变动记录
     *
     * @param accountPurseAlterRecords
     */
    void saveAccountPurseAlterRecord(List<AccountPurseAlterRecordVO> accountPurseAlterRecords);

    /**
     * 分页查询客户账户变动记录
     *
     * @param req 变动记录查询
     * @return 变动记录分页
     */
    Page<AccountPurseAlterRecordVO> queryAccountPurseAlterRecords(AccountPurseAlterRecordQuery req);

    /**
     * 查询渠道商提现记录
     *
     * <p>变动记录与提现申请(审核中)的 union all 分页</p>
     *
     * @param req 变动记录查询
     * @return 提现记录分页
     */
    Page<AccountPurseAlterRecordVO> queryChannelRollOutRecords(AccountPurseAlterRecordQuery req);

    /**
     * 查询供应商累计结算数据
     *
     * @return
     */
    Money querySupplierTotalSettle();

    Money querySupplierSellAfter();

    /**
     * 分页查询余额/CCI币账户用户列表
     *
     * @param query 用户列表查询 (科目 + 可选账号过滤 + 分页)
     * @return 账户分页 (开户时间倒序、ID倒序)
     */
    Page<AccountPurseVO> queryPurseUserPage(PurseUserPageQuery query);

    /**
     * 汇总钱包科目全部账户的当前余额与累计入账
     *
     * @param purseType 钱包科目
     * @return 聚合结果, 无数据时为 0
     */
    PurseAggregateDTO sumPurseAggregate(PurseEnum.Type purseType);

    /**
     * 清理所有钱包账户中已过期的限时余额
     *
     * <p>扫描 {@code expireTime <= now} 的账户记录,
     * 从 {@code ext.expireTimes} 移除过期项并扣减 {@code termAmount}/{@code amount}。</p>
     *
     * @return 清理的账户数
     */
    int cleanExpiredTermAmount();


}
