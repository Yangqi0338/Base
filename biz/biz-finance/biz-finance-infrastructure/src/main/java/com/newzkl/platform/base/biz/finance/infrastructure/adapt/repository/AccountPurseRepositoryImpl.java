package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseAlterRecordDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountPurseDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.AccountTripartitePurseDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseAlterRecordDO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseDO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountTripartitePurseDO;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author niu
 * @description: 账户数据服务实现
 * @date 2023/12/18 15:38
 */
@Repository
@RequiredArgsConstructor
public class AccountPurseRepositoryImpl extends RepositorySupport implements AccountPurseRepository {

    private final AccountTripartitePurseDAO accountTripartitePurseDAO;

    private final AccountPurseDAO accountPurseDAO;
    private final AccountPurseAssembler accountPurseAssembler;

    private final AccountPurseAlterRecordDAO accountPurseAlterRecordDAO;

    private final AccountApi accountApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addAccountPurse(List<AddAccountPurseReq> req) {
        List<AccountPurseVO> entityList = accountPurseAssembler.req2VO(req);
        // 开户即写 0 而非 NULL: 余额列参与累加, NULL 会让后续 +N 永远为 NULL; 口径对齐 new-scm insert initAmount
        for (int i = 0; i < entityList.size(); i++) {
            Money initAmount = req.get(i).getInitAmount();
            Money init = Money.isNull(initAmount) ? Money.ZERO : initAmount;
            entityList.get(i).setAmount(init);
            entityList.get(i).setTotalAmount(init);
        }
        accountPurseDAO.insert(TransferUtils.transfers(entityList, AccountPurseDO.class));
    }

    @Override
    public List<AccountPurseVO> queryAccountPurse(AccountPurseQuery req) {
        LambdaQueryWrapper<AccountPurseDO> queryWrapper = accountPurseDAO.getLw(req);
        List<AccountPurseDO> entityList = accountPurseDAO.selectList(queryWrapper);
        return TransferUtils.transfers(entityList, AccountPurseVO.class);
    }

    @Override
    public AccountPurseVO queryAccountPurchasePurse(AccountPurseQuery req) {
        LambdaQueryWrapper<AccountPurseDO> queryWrapper = accountPurseDAO.getLw(req);
        AccountPurseDO entity = accountPurseDAO.selectOne(queryWrapper);
        ThrowsException.isNull(entity, "账户不能为空");
        AccountPurseVO accountPurseVO = TransferUtils.transfer(entity, AccountPurseVO::new);
        AccountGroupVO account = accountApi.account(
                entity.getAccountType().getIdentity().getClient(),
                SecurityUtils.getAccountId());
        if (ObjectUtil.isNotNull(account)) {
            accountPurseVO.setHeadImg(account.getHead());
            accountPurseVO.setName(account.getNickname());
        }
        return accountPurseVO;
    }


    @Override
    public List<BatchQueryAccountPurseRes> batchQueryAccountEarning(AccountPurseQuery query) {
        LambdaQueryWrapper<AccountPurseDO> queryWrapper = accountPurseDAO.getLw(query);
        List<AccountPurseDO> entityList = accountPurseDAO.selectList(queryWrapper);
        return accountPurseAssembler.do2BatchResList(TransferUtils.transfers(entityList, AccountPurseVO.class));
    }

    @Override
    public void addAccountTripartitePurse(AccountTripartitePurseVO accountTripartitePurse) {
        // 只增不查不维护: 汇付开户成功后纯 insert 落库, 不做存在性判断与更新
        AccountTripartitePurseDO accountTripartite = TransferUtils.transfer(accountTripartitePurse, AccountTripartitePurseDO::new);
        accountTripartitePurseDAO.insert(accountTripartite);
    }

    @Override
    public Page<AccountTripartitePurseVO> queryAccountTripartitePursePage(AccountTripartitePurseQuery query) {
        Page<AccountTripartitePurseDO> page = accountTripartitePurseDAO.selectPage(
                RepositorySupport.page(query), accountTripartitePurseDAO.getLw(query));
        return TransferUtils.transferPage(page, AccountTripartitePurseVO.class);
    }

    @Override
    public AccountTripartitePurseVO queryAccountTripartitePurse(Long accountId) {
        AccountTripartitePurseQuery query = new AccountTripartitePurseQuery();
        query.setAccountId(accountId);
        AccountTripartitePurseDO accountTripartitePurse = getOne(accountTripartitePurseDAO, accountTripartitePurseDAO.getLw(query));
        AccountTripartitePurseVO accountTripartite = new AccountTripartitePurseVO();
        if (accountTripartitePurse != null){
            accountTripartite.setAccountId(accountTripartitePurse.getAccountId());
            accountTripartite.setAccountName(accountTripartitePurse.getAccountName());
            accountTripartite.setAmount(accountTripartitePurse.getAmount());
            accountTripartite.setOidUserNo(accountTripartitePurse.getOidUserNo());
            accountTripartite.setUserStatus(accountTripartitePurse.getUserStatus());
            accountTripartite.setRemark(accountTripartitePurse.getRemark());
            accountTripartite.setAccountType(accountTripartitePurse.getAccountType());
            accountTripartite.setBankNo(accountTripartitePurse.getBankNo());
            accountTripartite.setCreateTime(accountTripartitePurse.getCreateTime());
            accountTripartite.setCommitInfo(accountTripartitePurse.getCommitInfo());
        }
        return accountTripartite;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int addAccountPurseAmount(AccountPurseQuery query, Money amount, boolean isAddTotal, boolean isAddTotalPurse) {
        if (isAddTotalPurse) {
            // 非总账号且要增加总账户资金
            // QuerySupport#add 在 list 为 null 时是在**新 list** 上追加并返回, 不改原对象,
            // 丢返回值会让 TOTAL 静默丢失, 必须赋回
            query.setPurseTypeList(query.add(query.getPurseTypeList(), PurseEnum.Type.TOTAL));
        }

        // 余额列历史存在 NULL (旧开户写 NULL), NULL + N 恒为 NULL, 累加前必须 COALESCE 归零;
        // 金额取自 Money.getCent() (long), 非外部拼接串, 直接落 SQL 段无注入面
        long cent = amount.getCent();
        LambdaUpdateWrapper<AccountPurseDO> uw = accountPurseDAO.getLw(query)
                .toUpdate()
                .setSql("amount = COALESCE(amount, 0) + " + cent)
                .setSql(isAddTotal,"total_amount = COALESCE(total_amount, 0) + " + cent);
        return accountPurseDAO.update(uw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int subAccountPurseAmount(AccountPurseQuery query, Money amount, boolean isSubTotal, boolean isSubTotalPurse, boolean isNegative) {
        if (isSubTotalPurse) {
            // 非总账号且要增加总账户资金
            // 同 addAccountPurseAmount: QuerySupport#add 对 null list 返回新 list, 丢返回值即静默丢 TOTAL
            query.setPurseTypeList(query.add(query.getPurseTypeList(), PurseEnum.Type.TOTAL));
        }

        long cent = amount.getCent();
        LambdaUpdateWrapper<AccountPurseDO> uw = accountPurseDAO.getLw(query)
                .toUpdate()
                // 若是不允许负数, 则余额必须不小于本次扣款额
                .ge(!isNegative, AccountPurseDO::getAmount, cent)
                // 扣减同样 COALESCE: 允许负数的科目历史 NULL 行, 扣款不能继续 NULL 蔓延
                .setSql("amount = COALESCE(amount, 0) - " + cent);

        return accountPurseDAO.update(uw);
    }

    @Override
    public void saveAccountPurseAlterRecord(List<AccountPurseAlterRecordVO> accountPurseAlterRecords) {
        if (CollUtil.isEmpty(accountPurseAlterRecords)) return;
        List<AccountPurseAlterRecordDO> recordList = TransferUtils.transfers(accountPurseAlterRecords, AccountPurseAlterRecordDO.class);
        accountPurseAlterRecordDAO.insert(recordList);
    }

    @Override
    public Page<AccountPurseAlterRecordVO> queryAccountPurseAlterRecords(AccountPurseAlterRecordQuery query) {
        Page<AccountPurseAlterRecordDO> page = accountPurseAlterRecordDAO.selectPage(RepositorySupport.page(query), accountPurseAlterRecordDAO.getLw(query));
        return TransferUtils.transferPage(page, AccountPurseAlterRecordVO.class);
    }

    @Override
    public Page<AccountPurseAlterRecordVO> queryChannelRollOutRecords(AccountPurseAlterRecordQuery query) {
        return accountPurseAlterRecordDAO.queryChannelRollOutRecords(RepositorySupport.page(query), query);
    }

    @Override
    public Money querySupplierTotalSettle() {
        return accountPurseAlterRecordDAO.querySupplierSettleData(PurseEnum.AlterType.SUPPLIER_SETTLE.getCode());
    }

    @Override
    public Money querySupplierSellAfter() {
        return accountPurseAlterRecordDAO.querySupplierSettleData(PurseEnum.AlterType.SELL_AFTER.getCode());
    }
}
