package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;
import cn.hutool.core.lang.Opt;
import com.newzkl.platform.base.biz.finance.model.purse.vo.*;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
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
import java.util.Map;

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
    public long countPackagePurchases(Long accountId, PurseEnum.User accountType, List<Long> packageIds) {
        if (accountId == null || accountType == null || CollUtil.isEmpty(packageIds)) {
            return 0L;
        }
        // 一笔购买的基础/赠送流水共用 join_record_key, 按该键去重才与购买次数一致
        QueryWrapper<AccountPurseAlterRecordDO> wrapper = new QueryWrapper<>();
        wrapper.select("COUNT(DISTINCT join_record_key) AS packagePurchaseCount")
                .eq("account_id", accountId)
                .eq("account_type", accountType.getCode())
                .in("join_record_id", packageIds)
                .in("alter_type", List.of(PurseEnum.AlterType.PACKAGE_BUY.getCode(),
                        PurseEnum.AlterType.PACKAGE_GIFT.getCode()));
        List<Map<String, Object>> rows = accountPurseAlterRecordDAO.selectMaps(wrapper);
        if (CollUtil.isEmpty(rows) || rows.get(0) == null || rows.get(0).isEmpty()) {
            return 0L;
        }
        // 聚合列只有一列, 不依赖别名大小写
        Object count = rows.get(0).values().iterator().next();
        return count == null ? 0L : ((Number) count).longValue();
    }

    @Override
    public Money querySupplierTotalSettle() {
        return accountPurseAlterRecordDAO.querySupplierSettleData(PurseEnum.AlterType.SUPPLIER_SETTLE.getCode());
    }

    @Override
    public Money querySupplierSellAfter() {
        return accountPurseAlterRecordDAO.querySupplierSettleData(PurseEnum.AlterType.SELL_AFTER.getCode());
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
