package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;
import cn.hutool.core.lang.Opt;
import com.newzkl.platform.base.biz.finance.model.purse.vo.*;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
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
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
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
        List<AccountPurseVO> purseList = TransferUtils.transfers(entityList, AccountPurseVO.class);
        for (int i = 0; i < purseList.size(); i++) {
            fillGiftAmount(purseList.get(i), entityList.get(i));
        }
        return purseList;
    }

    @Override
    public AccountPurseVO queryAccountPurchasePurse(AccountPurseQuery req) {
        LambdaQueryWrapper<AccountPurseDO> queryWrapper = accountPurseDAO.getLw(req);
        AccountPurseDO entity = accountPurseDAO.selectOne(queryWrapper);
        ThrowsException.isNull(entity, "账户不能为空");
        AccountPurseVO accountPurseVO = TransferUtils.transfer(entity, AccountPurseVO::new);
        fillGiftAmount(accountPurseVO, entity);
        AccountGroupVO account = accountApi.account(
                entity.getAccountType().getIdentity().getClient(),
                SecurityUtils.getAccountId());
        if (ObjectUtil.isNotNull(account)) {
            accountPurseVO.setHeadImg(account.getHead());
            accountPurseVO.setName(account.getNickname());
        }
        return accountPurseVO;
    }

    /**
     * 按 GIFT 明细汇总剩余赠送额度
     *
     * <p>仅商品位/算力/上链次数科目返回; 基础额度由 amount 减去赠送额度得到</p>
     *
     * @param purseVO 账户视图, 原地填充
     * @param entity  账户持久化对象
     */
    private void fillGiftAmount(AccountPurseVO purseVO, AccountPurseDO entity) {
        if (purseVO == null) {
            return;
        }
        // 仅有限期科目(商品位/上链/算力)有赠送额度概念, 其余科目不外露
        if (entity.getPurseType() == null || !entity.getPurseType().isHasTerm()) {
            return;
        }
        Money giftAmount = Money.ZERO;
        PurseExt ext = entity.getExt();
        if (ext != null && CollUtil.isNotEmpty(ext.getExpireTimes())) {
            for (TermAmountVO term : ext.getExpireTimes()) {
                if (term.getType() == PurseEnum.TermType.GIFT && term.getAmount() != null) {
                    giftAmount = giftAmount.add(term.getAmount());
                }
            }
        }
        purseVO.setGiftAmount(giftAmount);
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
    public List<AccountTripartitePurseVO> queryAccountTripartitePurseList(AccountTripartitePurseQuery query) {
        List<AccountTripartitePurseDO> list = accountTripartitePurseDAO.selectList(accountTripartitePurseDAO.getLw(query));
        if (CollUtil.isEmpty(list)) {
            return new ArrayList<>();
        }
        return TransferUtils.transfers(list, AccountTripartitePurseVO.class);
    }

    @Override
    public int clearBankCardDefault(Long accountId) {
        AccountTripartitePurseQuery query = new AccountTripartitePurseQuery();
        query.setAccountId(accountId);
        query.setDataType(PurseEnum.TripartitePurseDataType.BANK_CARD);
        LambdaUpdateWrapper<AccountTripartitePurseDO> uw = accountTripartitePurseDAO.getLw(query)
                .toUpdate()
                .set(AccountTripartitePurseDO::getIsDefault, CommonEnum.YesOrNo.NO);
        return accountTripartitePurseDAO.update(uw);
    }

    @Override
    public int markBankCardDefault(Long accountId, String bankNo) {
        AccountTripartitePurseQuery query = new AccountTripartitePurseQuery();
        query.setAccountId(accountId);
        query.setDataType(PurseEnum.TripartitePurseDataType.BANK_CARD);
        query.setBankNo(bankNo);
        LambdaUpdateWrapper<AccountTripartitePurseDO> uw = accountTripartitePurseDAO.getLw(query)
                .toUpdate()
                .set(AccountTripartitePurseDO::getIsDefault, CommonEnum.YesOrNo.YES);
        return accountTripartitePurseDAO.update(uw);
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
            accountTripartite.setThirdPartyPurseExt(accountTripartitePurse.getPurseExt());
        }
        return accountTripartite;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int addAccountPurseAmount(AccountPurseQuery query, Money amount, boolean isAddTotal, PurseEnum.Type type, TermAmountVO expire) {
        if (type.isTotalRelation()) {
            // 非总账号且要增加总账户资金
            // QuerySupport#add 在 list 为 null 时是在**新 list** 上追加并返回, 不改原对象,
            // 丢返回值会让 TOTAL 静默丢失, 必须赋回
            query.setPurseTypeList(query.add(query.getPurseTypeList(), PurseEnum.Type.TOTAL));
        }
        amount = Money.ZERO.add(amount);

        LocalDateTime expireTime = null;
        Money termAmount = Money.ZERO;
        PurseExt purseExt = null;
        if (type.isHasTerm() && expire != null) {
            // expire.amount 是 amount 中的限时部分, 不能再叠加到余额, 否则充值金额翻倍;
            // 到期时间为空表示永久赠送, 只落类型明细用于基础/赠送拆分, 不计入 termAmount
            if (expire.getTime() != null) {
                termAmount = termAmount.add(expire.getAmount());
                expireTime = expire.getTime();
            }
            // 追加限时明细: 过期任务按 ext.expireTimes 扫描; 用单账户条件查询, 避免 purseTypeList 含 TOTAL 时命中多行
            LambdaQueryWrapper<AccountPurseDO> accountQuery = new LambdaQueryWrapper<>();
            accountQuery.eq(AccountPurseDO::getAccountId, query.getAccountId())
                    .eq(AccountPurseDO::getAccountType, query.getAccountType())
                    .eq(AccountPurseDO::getPurseType, type);
            AccountPurseDO account = accountPurseDAO.selectOne(accountQuery);
            if (account != null) {
                purseExt = account.getExt() == null ? new PurseExt() : account.getExt();
                List<TermAmountVO> expireTimes = purseExt.getExpireTimes() == null
                        ? new ArrayList<>() : new ArrayList<>(purseExt.getExpireTimes());
                expireTimes.add(expire);
                purseExt.setExpireTimes(expireTimes);
            }
        }
        LambdaUpdateWrapper<AccountPurseDO> uw = accountPurseDAO.getLw(query)
                .toUpdate()
                .setIncrBy(AccountPurseDO::getAmount, amount)
                .setIncrBy(AccountPurseDO::getTermAmount, termAmount)
                .setMinTime(AccountPurseDO::getExpireTime, expireTime)
                .setIncrBy(isAddTotal, AccountPurseDO::getTotalAmount, amount);
        int rows = accountPurseDAO.update(uw);
        if (purseExt != null) {
            // ext 只写科目行, 不能跟随计入总账户的 UPDATE 写到 TOTAL 行
            // SET 走实体元数据, @JsonSerializable 的 typeHandler 自动生效; Wrapper 只当 WHERE, 不能再调 set
            LambdaUpdateWrapper<AccountPurseDO> extCondition = new LambdaUpdateWrapper<>();
            extCondition.eq(AccountPurseDO::getAccountId, query.getAccountId())
                    .eq(AccountPurseDO::getAccountType, query.getAccountType())
                    .eq(AccountPurseDO::getPurseType, type);
            AccountPurseDO extUpdate = new AccountPurseDO();
            extUpdate.setExt(purseExt);
            accountPurseDAO.update(extUpdate, extCondition);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int subAccountPurseAmount(AccountPurseQuery query, Money amount, boolean isSubTotal, PurseEnum.Type type) {
        if (type.isTotalRelation()) {
            // 非总账号且要增加总账户资金
            query.setPurseTypeList(query.add(query.getPurseTypeList(), PurseEnum.Type.TOTAL));
        }

        Money termWriteOffAmount = Money.ZERO;
        LocalDateTime expireTime = null;
        PurseExt purseExt = null;
        if (type.isHasTerm()) {
            // 限时明细必须先加行锁再读改写: 并发扣款若各自按快照读改写 ext, 后提交的会覆盖先提交的核销结果
            // 单账户条件查询, 避免 purseTypeList 含 TOTAL 时命中多行
            LambdaQueryWrapper<AccountPurseDO> accountQuery = new LambdaQueryWrapper<>();
            accountQuery.eq(AccountPurseDO::getAccountId, query.getAccountId())
                    .eq(AccountPurseDO::getAccountType, query.getAccountType())
                    .eq(AccountPurseDO::getPurseType, type)
                    .last("FOR UPDATE");
            AccountPurseDO account = accountPurseDAO.selectOne(accountQuery);
            if (account != null && account.getExt() != null) {
                purseExt = account.getExt();
                List<TermAmountVO> expireTimes = purseExt.getExpireTimes() == null
                        ? new ArrayList<>() : new ArrayList<>(purseExt.getExpireTimes());
                expireTimes.sort(Comparator.comparing(TermAmountVO::getTime, Comparator.nullsLast(Comparator.naturalOrder())));

                // 按到期时间升序逐条核销: 每条扣 min(剩余待扣, 明细余额), 用尽的移除, 未用尽的保留剩余金额
                Money remainAmount = amount;
                List<TermAmountVO> remainExpireTimes = new ArrayList<>();
                for (TermAmountVO expire : expireTimes) {
                    Money expireAmount = Opt.ofNullable(expire.getAmount()).orElse(Money.ZERO);
                    if (!remainAmount.greaterThanZero() || !expireAmount.greaterThanZero()) {
                        remainExpireTimes.add(expire);
                        continue;
                    }
                    Money takeAmount = remainAmount.greaterThan(expireAmount) ? expireAmount : remainAmount;
                    if (expire.getTime() != null) {
                        termWriteOffAmount = termWriteOffAmount.add(takeAmount);
                    }
                    remainAmount = remainAmount.subtract(takeAmount);
                    Money leftAmount = expireAmount.subtract(takeAmount);
                    if (leftAmount.greaterThanZero()) {
                        TermAmountVO remainExpire = new TermAmountVO();
                        remainExpire.setType(expire.getType());
                        remainExpire.setTime(expire.getTime());
                        remainExpire.setAmount(leftAmount);
                        remainExpire.setTotalAmount(expire.getTotalAmount());
                        remainExpireTimes.add(remainExpire);
                    }
                }
                purseExt.setExpireTimes(remainExpireTimes);
                // 剩余明细为空时清空最早过期时间
                expireTime = remainExpireTimes.isEmpty() ? null : remainExpireTimes.get(0).getTime();
            }
        }

        BaseLambdaQueryWrapper<AccountPurseDO> queryWrapper = accountPurseDAO.getLw(query);

        // 若是不允许负数, 则余额必须不小于本次扣款额
        queryWrapper.ge(!type.isNegative(), AccountPurseDO::getAmount, amount);
        LambdaUpdateWrapper<AccountPurseDO> uw = queryWrapper
                .toUpdate()
                // 扣减; 限时额度是 amount 中的一部分, 已核销的限时明细同步从 term_amount 扣减;
                // 永久赠送明细只从 amount 扣减, 不影响 term_amount
                .setDecrBy(AccountPurseDO::getAmount, amount)
                .setDecrBy(AccountPurseDO::getTermAmount, termWriteOffAmount)
                .setDecrBy(isSubTotal, AccountPurseDO::getTotalAmount, amount)
                ;
        if (purseExt != null) {
            // 明细可能被扣空, expire_time 需显式置 null, 不能沿用 setMinTime(只保留更早值)
            uw.set(AccountPurseDO::getExpireTime, expireTime);
        }

        int rows = accountPurseDAO.update(uw);
        if (rows > 0 && purseExt != null) {
            // ext 只写科目行, 不能跟随计入总账户的 UPDATE 写到 TOTAL 行
            // SET 走实体元数据, @JsonSerializable 的 typeHandler 自动生效; Wrapper 只当 WHERE, 不能再调 set
            LambdaUpdateWrapper<AccountPurseDO> extCondition = new LambdaUpdateWrapper<>();
            extCondition.eq(AccountPurseDO::getAccountId, query.getAccountId())
                    .eq(AccountPurseDO::getAccountType, query.getAccountType())
                    .eq(AccountPurseDO::getPurseType, type);
            AccountPurseDO extUpdate = new AccountPurseDO();
            extUpdate.setExt(purseExt);
            accountPurseDAO.update(extUpdate, extCondition);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int freezeAccountPurseAmount(AccountPurseQuery query, Money amount, PurseEnum.Type type) {
        amount = Money.ZERO.add(amount);
        BaseLambdaQueryWrapper<AccountPurseDO> queryWrapper = accountPurseDAO.getLw(query);
        // 冻结守卫: 可用余额必须不小于冻结额; 只挪列不动总额, TOTAL 行不参与
        queryWrapper.ge(AccountPurseDO::getAmount, amount);
        LambdaUpdateWrapper<AccountPurseDO> uw = queryWrapper
                .toUpdate()
                .setDecrBy(AccountPurseDO::getAmount, amount)
                .setIncrBy(AccountPurseDO::getFrozenAmount, amount);
        return accountPurseDAO.update(uw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int subFrozenAccountPurseAmount(AccountPurseQuery query, Money amount, PurseEnum.Type type) {
        amount = Money.ZERO.add(amount);
        int rows = 0;
        if (type.isTotalRelation()) {
            // 计入总账户的科目冻结出账是真实出账, 连带扣 TOTAL 行余额 (totalAmount 累计入账口径不动);
            // 先扣 TOTAL 再扣科目行, 任一行命中 0 行由行数守卫统一判失败回滚
            // 自研 wrapper 才有 Money 重载, MP 原生 setDecrBy 只收 Number; 链式返回父类型, Money 重载须独立语句
            BaseLambdaUpdateWrapper<AccountPurseDO> totalUw = new BaseLambdaUpdateWrapper<>();
            totalUw.eq(AccountPurseDO::getAccountId, query.getAccountId())
                    .eq(AccountPurseDO::getAccountType, query.getAccountType())
                    .eq(AccountPurseDO::getPurseType, PurseEnum.Type.TOTAL)
                    .ge(AccountPurseDO::getAmount, amount);
            totalUw.setDecrBy(AccountPurseDO::getAmount, amount);
            rows += accountPurseDAO.update(totalUw);
        }
        BaseLambdaQueryWrapper<AccountPurseDO> queryWrapper = accountPurseDAO.getLw(query);
        // 扣冻结守卫: 冻结额必须不小于扣减额
        queryWrapper.ge(AccountPurseDO::getFrozenAmount, amount);
        LambdaUpdateWrapper<AccountPurseDO> uw = queryWrapper
                .toUpdate()
                .setDecrBy(AccountPurseDO::getFrozenAmount, amount);
        rows += accountPurseDAO.update(uw);
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int unfreezeAccountPurseAmount(AccountPurseQuery query, Money amount, PurseEnum.Type type) {
        amount = Money.ZERO.add(amount);
        BaseLambdaQueryWrapper<AccountPurseDO> queryWrapper = accountPurseDAO.getLw(query);
        // 解冻守卫: 冻结额必须不小于解冻额; 只挪列不动总额, TOTAL 行不参与
        queryWrapper.ge(AccountPurseDO::getFrozenAmount, amount);
        LambdaUpdateWrapper<AccountPurseDO> uw = queryWrapper
                .toUpdate()
                .setIncrBy(AccountPurseDO::getAmount, amount)
                .setDecrBy(AccountPurseDO::getFrozenAmount, amount);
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

    @Override
    public Page<AccountPurseVO> queryPurseUserPage(PurseUserPageQuery query) {
        LambdaQueryWrapper<AccountPurseDO> wrapper = new LambdaQueryWrapper<AccountPurseDO>()
                .eq(AccountPurseDO::getPurseType, query.getPurseType())
                .in(CollUtil.isNotEmpty(query.getAccountIdList()),
                        AccountPurseDO::getAccountId, query.getAccountIdList())
                .orderByDesc(AccountPurseDO::getCreateTime)
                .orderByDesc(AccountPurseDO::getId);
        Page<AccountPurseDO> page = accountPurseDAO.selectPage(RepositorySupport.page(query), wrapper);
        return TransferUtils.transferPage(page, AccountPurseVO.class);
    }

    @Override
    public PurseAggregateDTO sumPurseAggregate(PurseEnum.Type purseType) {
        PurseAggregateDTO result = accountPurseDAO.sumPurseAggregate(purseType.getCode());
        if (result == null) {
            result = new PurseAggregateDTO();
            result.setAmount(Money.ZERO);
            result.setTotalAmount(Money.ZERO);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public int cleanExpiredTermAmount() {
        LocalDateTime now = LocalDateTime.now();

        // 查询所有有限时余额且最早过期时间已到的账户
        BaseLambdaQueryWrapper<AccountPurseDO> queryWrapper = new BaseLambdaQueryWrapper<>(AccountPurseDO.class);
        queryWrapper.gt(AccountPurseDO::getTermAmount, Money.ZERO)
                .le(AccountPurseDO::getExpireTime, now);

        List<AccountPurseDO> expiredAccounts = accountPurseDAO.selectList(queryWrapper);
        if (CollUtil.isEmpty(expiredAccounts)) {
            return 0;
        }

        int cleanedCount = 0;
        for (AccountPurseDO account : expiredAccounts) {
            PurseExt ext = account.getExt();
            if (ext == null || CollUtil.isEmpty(ext.getExpireTimes())) {
                continue;
            }

            List<TermAmountVO> expireTimes = ext.getExpireTimes();
            Money totalExpiredAmount = Money.ZERO;
            LocalDateTime newEarliestExpireTime = null;

            // 过滤掉已过期的记录，累加过期金额; 到期时间为空表示永久有效, 必须保留
            List<TermAmountVO> validTerms = new ArrayList<>();
            for (TermAmountVO term : expireTimes) {
                if (term.getTime() == null || term.getTime().isAfter(now)) {
                    validTerms.add(term);
                    // 记录最早的未过期时间, 永久明细不参与最早到期时间计算
                    if (term.getTime() != null
                            && (newEarliestExpireTime == null || term.getTime().isBefore(newEarliestExpireTime))) {
                        newEarliestExpireTime = term.getTime();
                    }
                } else {
                    // 累加过期金额
                    if (term.getAmount() != null) {
                        totalExpiredAmount = totalExpiredAmount.add(term.getAmount());
                    }
                }
            }

            // 如果有过期金额需要清理
            if (totalExpiredAmount.greaterThan(Money.ZERO)) {
                ext.setExpireTimes(validTerms);

                LambdaUpdateWrapper<AccountPurseDO> uw = new LambdaUpdateWrapper<>();
                uw.eq(AccountPurseDO::getId, account.getId())
                  .setDecrBy(AccountPurseDO::getTermAmount, totalExpiredAmount.getCent())
                  .setDecrBy(AccountPurseDO::getAmount, totalExpiredAmount.getCent())
                  .set(AccountPurseDO::getExpireTime, newEarliestExpireTime)
                  .set(AccountPurseDO::getExt, ext);

                accountPurseDAO.update(uw);
                cleanedCount++;
            }
        }

        return cleanedCount;
    }
}
