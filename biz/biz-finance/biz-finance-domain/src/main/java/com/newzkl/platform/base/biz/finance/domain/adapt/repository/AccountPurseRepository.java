package com.newzkl.platform.base.biz.finance.domain.adapt.repository;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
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
    int subAccountPurseAmount(AccountPurseQuery query, Money amount, boolean isSubTotal, PurseEnum.Type type, List<TermAmountVO> expires);

    /**
     * 获取期限价格
     * @param query 查询账户对象
     * @return
     */
    List<TermAmountVO> getTermAmount(AccountPurseQuery query);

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
     * 按购买请求号去重统计套餐购买次数
     *
     * @param accountId   账号ID
     * @param accountType 客户类型
     * @param packageIds  套餐ID集合
     * @return 已购次数
     */
    long countPackagePurchases(Long accountId, PurseEnum.User accountType, List<Long> packageIds);

    /**
     * 查询供应商累计结算数据
     *
     * @return
     */
    Money querySupplierTotalSettle();

    Money querySupplierSellAfter();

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
