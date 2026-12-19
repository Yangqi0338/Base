package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.spi.AppMarketRewardPlanSpi;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseUserPageQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.TotalSupplierSettleDataRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PurseUserVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author niu
 * @description: 客户账户服务接口实现
 * @date 2023/12/18 15:27
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AccountPurseDomainImpl implements AccountPurseDomain {

    private final AccountPurseRepository accountPurseRepository;
    private final AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;
    private final AccountApi accountApi;
    private final WithdrawRepository withdrawRepository;

    @Autowired
    private ObjectProvider<AppMarketRewardPlanSpi> appMarketRewardPlanSpiProvider;

    @Override
    public void addAccountPurse(List<AddAccountPurseReq> req) {
        accountPurseRepository.addAccountPurse(req);
    }

    @Override
    public List<AccountPurseVO> queryAccountPurse(AccountPurseQuery req) {
        if (req.getAccountType() == null && !isPrivilegedAccountQuery(req)) {
            req.setAccountType(PurseEnum.User.getByRole(SecurityUtils.getIdentity()));
        }
        List<AccountPurseVO> purseList = accountPurseRepository.queryAccountPurse(req);
        purseList.forEach(this::fillSeatNum);
        purseList.forEach(this::fillComputingNum);
        fillPendingEntryAmount(purseList);
        PurseEnum.User accountType = req.getAccountType();
        purseList.forEach(purse -> fillWithdrawStats(purse, accountType));
        purseList.forEach(this::fillCciUsedAmount);
        return purseList;
    }

    private boolean isPrivilegedAccountQuery(AccountPurseQuery req) {
        AccountEnum.Client client = SecurityUtils.getClientOrNull();
        boolean privileged = client == AccountEnum.Client.ADMIN || client == AccountEnum.Client.MMT_CHANNEL;
        return privileged && CollUtil.isNotEmpty(req.getAccountIdList());
    }

    private void fillPendingEntryAmount(List<AccountPurseVO> purseList) {
        Map<PurseEnum.Type, List<Long>> accountIdsByType = new LinkedHashMap<>();
        for (AccountPurseVO purse : purseList) {
            if (purse == null || purse.getAccountId() == null || purse.getPurseType() == null) {
                continue;
            }
            if (purse.getPurseType() == PurseEnum.Type.BALANCE
                    || purse.getPurseType() == PurseEnum.Type.CCI_COIN) {
                accountIdsByType.computeIfAbsent(purse.getPurseType(), key -> new ArrayList<>())
                        .add(purse.getAccountId());
            }
        }
        if (accountIdsByType.isEmpty()) {
            return;
        }
        AppMarketRewardPlanSpi rewardPlanSpi = getRewardPlanSpi();
        Map<PurseEnum.Type, Map<Long, Money>> pendingMapByType = new HashMap<>();
        if (rewardPlanSpi == null) {
            log.warn("应用市场奖励计划 SPI 未装配, 单账户待入账金额按0返回, purseTypes={}", accountIdsByType.keySet());
        } else {
            accountIdsByType.forEach((purseType, accountIds) -> {
                List<Long> distinctIds = accountIds.stream().filter(Objects::nonNull).distinct().toList();
                if (distinctIds.isEmpty()) {
                    return;
                }
                Map<Long, Money> sums = rewardPlanSpi.sumPendingInstallmentByAccounts(purseType, distinctIds);
                pendingMapByType.put(purseType, sums == null ? Collections.emptyMap() : sums);
            });
        }
        for (AccountPurseVO purse : purseList) {
            if (purse == null || purse.getAccountId() == null || purse.getPurseType() == null) {
                continue;
            }
            if (purse.getPurseType() != PurseEnum.Type.BALANCE
                    && purse.getPurseType() != PurseEnum.Type.CCI_COIN) {
                continue;
            }
            Map<Long, Money> pendingMap = pendingMapByType.getOrDefault(purse.getPurseType(), Collections.emptyMap());
            Money pending = pendingMap.get(purse.getAccountId());
            purse.setPendingEntryAmount(pending == null ? Money.ZERO : pending);
        }
    }

    @Override
    public PurseAggregateDTO queryPurseAggregate(PurseEnum.Type purseType) {
        boolean supported = purseType == PurseEnum.Type.PURCHASE
                || purseType == PurseEnum.Type.GOODS_SEAT
                || purseType == PurseEnum.Type.GOODS_INCOME
                || purseType == PurseEnum.Type.BALANCE
                || purseType == PurseEnum.Type.CCI_COIN;
        ThrowsException.isTrue(!supported, BaseErrorCode.PARAM,
                "MMT 钱包汇总仅支持采购金、商品席位、结算账户、余额与CCI币科目");
        PurseAggregateDTO result = accountPurseRepository.sumPurseAggregate(purseType);
        if (result == null) {
            result = new PurseAggregateDTO();
            result.setAmount(Money.ZERO);
            result.setTotalAmount(Money.ZERO);
        }
        if (purseType == PurseEnum.Type.BALANCE || purseType == PurseEnum.Type.CCI_COIN) {
            result.setPendingEntryAmount(sumPendingInstallment(purseType));
        }
        return result;
    }

    @Override
    public Page<PurseUserVO> queryPurseUserPage(PurseUserPageQuery query) {
        ThrowsException.isTrue(query == null || (query.getPurseType() != PurseEnum.Type.BALANCE
                        && query.getPurseType() != PurseEnum.Type.CCI_COIN),
                BaseErrorCode.PARAM, "平台钱包用户列表仅支持余额与CCI币科目");
        List<Long> filterAccountIds = resolveUserFilterAccountIds(query);
        if (filterAccountIds != null && filterAccountIds.isEmpty()) {
            return emptyPurseUserPage(query);
        }
        PurseUserPageQuery repoQuery = new PurseUserPageQuery();
        repoQuery.setPurseType(query.getPurseType());
        repoQuery.setNickname(query.getNickname());
        if (filterAccountIds != null) {
            repoQuery.setAccountIdList(filterAccountIds);
        }
        repoQuery.reset();
        if (query.getPageNo() != null && query.getPageNo() > 0) {
            repoQuery.setPageNo(query.getPageNo());
        }
        if (query.getPageSize() != null && query.getPageSize() > 0) {
            repoQuery.setPageSize(query.getPageSize());
        }
        Page<AccountPurseVO> accountPage = accountPurseRepository.queryPurseUserPage(repoQuery);
        List<PurseUserVO> rows = new ArrayList<>();
        if (accountPage != null && accountPage.getRecords() != null) {
            for (AccountPurseVO account : accountPage.getRecords()) {
                if (account == null) {
                    continue;
                }
                PurseUserVO row = new PurseUserVO();
                row.setAccountId(account.getAccountId());
                row.setBalanceAmount(account.getAmount() == null ? Money.ZERO : account.getAmount());
                row.setSettledAmount(Money.ZERO);
                rows.add(row);
            }
        }
        long current = accountPage == null ? 1 : accountPage.getCurrent();
        long size = accountPage == null ? rows.size() : accountPage.getSize();
        long total = accountPage == null ? 0 : accountPage.getTotal();
        Page<PurseUserVO> page = new Page<>(current, size, total);
        page.setRecords(rows);
        if (!rows.isEmpty()) {
            fillPurseUserInfo(query.getPurseType(), rows);
        }
        return page;
    }

    private List<Long> resolveUserFilterAccountIds(PurseUserPageQuery query) {
        Long accountId = query.getAccountId();
        if (StrUtil.isBlank(query.getNickname())) {
            return accountId == null ? null : List.of(accountId);
        }
        List<Long> nicknameIds = accountApi.queryMemberAccountIdsByNickname(query.getNickname());
        if (CollUtil.isEmpty(nicknameIds)) {
            return List.of();
        }
        if (accountId == null) {
            return nicknameIds;
        }
        return nicknameIds.contains(accountId) ? List.of(accountId) : List.of();
    }

    private Page<PurseUserVO> emptyPurseUserPage(PurseUserPageQuery query) {
        long current = query.getPageNo() == null || query.getPageNo() < 1 ? 1 : query.getPageNo();
        long size = query.getPageSize() == null || query.getPageSize() < 1 ? 10 : query.getPageSize();
        Page<PurseUserVO> page = new Page<>(current, size, 0);
        page.setRecords(List.of());
        return page;
    }

    private void fillPurseUserInfo(PurseEnum.Type purseType, List<PurseUserVO> rows) {
        List<Long> accountIds = rows.stream()
                .map(PurseUserVO::getAccountId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return;
        }
        AppMarketRewardPlanSpi rewardPlanSpi = getRewardPlanSpi();
        Map<Long, Money> settledMap = Collections.emptyMap();
        if (rewardPlanSpi == null) {
            log.warn("应用市场奖励计划 SPI 未装配, 累计结算金额按0返回, purseType={}", purseType);
        } else {
            Map<Long, Money> sums = rewardPlanSpi.sumIssuedInstallmentByAccounts(purseType, accountIds);
            settledMap = sums == null ? Collections.emptyMap() : sums;
        }
        Map<Long, AccountGroupVO> accountMap = new HashMap<>();
        try {
            for (AccountGroupVO account : accountApi.accounts(null, accountIds)) {
                accountMap.put(account.getId(), account);
            }
        } catch (Exception e) {
            log.error("用户列表账号资料查询失败, 降级为不带昵称, accountIds={}", accountIds, e);
        }
        for (PurseUserVO row : rows) {
            Money settled = settledMap.get(row.getAccountId());
            row.setSettledAmount(settled == null ? Money.ZERO : settled);
            AccountGroupVO account = accountMap.get(row.getAccountId());
            if (account != null) {
                row.setNickname(account.getNickname());
                row.setHead(account.getHead());
            }
        }
    }

    private Money sumPendingInstallment(PurseEnum.Type purseType) {
        AppMarketRewardPlanSpi rewardPlanSpi = getRewardPlanSpi();
        if (rewardPlanSpi == null) {
            log.warn("应用市场奖励计划 SPI 未装配, 待入账金额按0返回, purseType={}", purseType);
            return Money.ZERO;
        }
        Money pending = rewardPlanSpi.sumPendingInstallment(purseType);
        return pending == null ? Money.ZERO : pending;
    }

    private AppMarketRewardPlanSpi getRewardPlanSpi() {
        return appMarketRewardPlanSpiProvider == null ? null : appMarketRewardPlanSpiProvider.getIfAvailable();
    }

    @Override
    public Page<AccountPurseAlterRecordVO> queryAccountPurseAlterRecordsWithAccountName(AccountPurseAlterRecordQuery req) {
        Page<AccountPurseAlterRecordVO> page = queryAccountPurseAlterRecords(req);
        fillAlterRecordAccountInfo(page.getRecords());
        return page;
    }

    private void fillAlterRecordAccountInfo(List<AccountPurseAlterRecordVO> records) {
        List<Long> accountIds = records.stream()
                .map(AccountPurseAlterRecordVO::getAccountId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return;
        }
        Map<Long, AccountGroupVO> accountMap = new HashMap<>();
        try {
            for (AccountGroupVO account : accountApi.accounts(null, accountIds)) {
                accountMap.put(account.getId(), account);
            }
        } catch (Exception e) {
            log.error("动账记录账户资料查询失败, 降级为不带账户名称与头像, accountIds={}", accountIds, e);
            return;
        }
        for (AccountPurseAlterRecordVO record : records) {
            AccountGroupVO account = accountMap.get(record.getAccountId());
            if (account != null) {
                record.setAccountName(account.getNickname());
                record.setAccountHead(account.getHead());
            }
        }
    }

    /**
     * 回填商品位个数的整型出参
     *
     * <p>商品位账户复用 {@code amount}(Money) 装个数, <b>1 分 = 1 个</b>: 直接取分值作为席位数,
     * 前端不再根据 Money 自行换算; 非商品位账户保持 null。</p>
     *
     * @param purseVO 账户视图, 原地填充
     */
    private void fillSeatNum(AccountPurseVO purseVO) {
        if (purseVO == null || purseVO.getPurseType() != PurseEnum.Type.GOODS_SEAT) {
            return;
        }
        Money amount = purseVO.getAmount();
        purseVO.setSeatNum(Money.isNull(amount) ? 0 : Math.toIntExact(amount.getCent()));
    }

    /**
     * 回填算力余额的整型出参
     *
     * <p>算力账户复用 {@code amount}(Money) 装算力整值, <b>1 分 = 1 个算力</b>:
     * 出参仅下发整型 {@code computingNum}, 同时清空 {@code amount}/{@code totalAmount},
     * 杜绝前端把算力值误读为人民币金额; 非算力账户保持 null。</p>
     *
     * @param purseVO 账户视图, 原地填充
     */
    private void fillComputingNum(AccountPurseVO purseVO) {
        if (purseVO == null || purseVO.getPurseType() != PurseEnum.Type.COMPUTING) {
            return;
        }
        Money amount = purseVO.getAmount();
        purseVO.setComputingNum(Money.isNull(amount) ? 0L : amount.getCent());
        // 算力行金额字段清空, 杜绝前端把算力整值误读为人民币
        purseVO.setAmount(null);
        purseVO.setTotalAmount(null);
    }

    /**
     * 回填余额账户的提现中/已提现金额
     *
     * <p>提现中/已提现口径为转出申请审核状态 AUDITING/SUCCESS 的申请金额合计, 不扣手续费,
     * 无记录返回 0; 仅余额科目返回, CCI币及其余科目不外露</p>
     *
     * @param purseVO     账户视图, 原地填充
     * @param accountType 客户类型 (转出申请查询条件)
     */
    private void fillWithdrawStats(AccountPurseVO purseVO, PurseEnum.User accountType) {
        if (purseVO == null || purseVO.getPurseType() != PurseEnum.Type.BALANCE
                || purseVO.getAccountId() == null) {
            return;
        }
        PurseEnum.User statAccountType = purseVO.getAccountType() != null
                ? purseVO.getAccountType() : accountType;
        purseVO.setWithdrawAuditingAmount(withdrawRepository.sumRollOutApplyAmount(
                purseVO.getAccountId(), statAccountType, PurseEnum.Type.BALANCE,
                List.of(AuditEnum.State.AUDITING)));
        purseVO.setWithdrawPassedAmount(withdrawRepository.sumRollOutApplyAmount(
                purseVO.getAccountId(), statAccountType, PurseEnum.Type.BALANCE,
                List.of(AuditEnum.State.SUCCESS)));
    }

    /**
     * 回填 CCI 币账户的已使用金额
     *
     * <p>统计方向为支出, 口径为累计入账总额减当前余额 ({@code totalAmount - amount});
     * 仅 CCI币科目返回, 其余科目保持 null</p>
     *
     * @param purseVO 账户视图, 原地填充
     */
    private void fillCciUsedAmount(AccountPurseVO purseVO) {
        if (purseVO == null || purseVO.getPurseType() != PurseEnum.Type.CCI_COIN) {
            return;
        }
        Money totalAmount = Money.isNull(purseVO.getTotalAmount()) ? Money.ZERO : purseVO.getTotalAmount();
        Money amount = Money.isNull(purseVO.getAmount()) ? Money.ZERO : purseVO.getAmount();
        purseVO.setUsedAmount(totalAmount.subtract(amount));
    }

    @Override
    public AccountPurseVO queryAccountPurchasePurse(AccountPurseQuery req) {
        AccountPurseVO accountPurseVO = accountPurseRepository.queryAccountPurchasePurse(req);
        if (accountPurseVO == null) {
            accountPurseVO = new AccountPurseVO();
            accountPurseVO.setAccountId(SecurityUtils.getAccountId());
            accountPurseVO.setAccountName(SecurityUtils.getUsername());
        }
        return accountPurseVO;
    }

    @Override
    public List<BatchQueryAccountPurseRes> batchQueryAccountEarning(AccountPurseQuery query) {
        return accountPurseRepository.batchQueryAccountEarning(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addAmount(AccountPurseAlterRecordReq... reqs) {
        doPurseAmount(true, true, EarningsEnum.PurseAlterTypeEnum.IN, reqs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refundAddAmount(AccountPurseAlterRecordReq... reqs) {
        doPurseAmount(true, false, EarningsEnum.PurseAlterTypeEnum.IN, reqs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void subAmount(AccountPurseAlterRecordReq... reqs) {
        doPurseAmount(true, false, EarningsEnum.PurseAlterTypeEnum.OUT, reqs);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void subAmount(boolean exception, AccountPurseAlterRecordReq... reqs) {
        doPurseAmount(exception, false, EarningsEnum.PurseAlterTypeEnum.OUT, reqs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollbackAmount(AccountPurseAlterRecordReq... reqs) {
        // TODO 检查是否可以回滚
        doPurseAmount(true, true, EarningsEnum.PurseAlterTypeEnum.OUT, reqs);
    }

    /**
     * 修改账户余额
     *
     * @param relateAward      是否关联账户流水
     * @param earningAlterType 加还是减
     * @param reqs             动账明细, 每条必带 accountId / accountType / purseType
     * @return 全部明细动账成功返回 true
     * @throws IllegalArgumentException 任一明细缺 accountId / accountType / purseType 时抛出,
     *                                  防止退化为无 WHERE 的全表 UPDATE
     * @throws BusinessException        任一明细命中行数不足(账户不存在, 或出账时科目/TOTAL 任一余额不足)时抛出并回滚
     */
    @Transactional(rollbackFor = Exception.class)
    public void doPurseAmount(boolean exception, boolean relateAward, EarningsEnum.PurseAlterTypeEnum earningAlterType, AccountPurseAlterRecordReq[] reqs) {
        if (ArrayUtil.isEmpty(reqs));

        List<AccountPurseAlterRecordVO> recordVOList = new ArrayList<>();
        for (AccountPurseAlterRecordReq req : reqs) {
            PurseEnum.Type purseType = req.getPurseType();
            // 动账作用域三要素缺一不可: 任一为空都会让 getLw 少拼一个 WHERE 条件, 扩大动账范围
            if (req.getAccountId() == null || req.getAccountType() == null || purseType == null) {
                throw new IllegalArgumentException(
                        "动账作用域不完整, 拒绝执行: accountId=" + req.getAccountId()
                                + ", accountType=" + req.getAccountType() + ", purseType=" + purseType);
            }
            AccountPurseQuery query = new AccountPurseQuery();
            query.setAccountId(req.getAccountId());
            query.setAccountType(req.getAccountType());
            query.setPurseType(purseType);

            int rows = 0;
            if (earningAlterType == EarningsEnum.PurseAlterTypeEnum.IN) {
                rows = accountPurseRepository.addAccountPurseAmount(query, req.getAmount(), relateAward, purseType, req.getExpire());
            } else if (earningAlterType == EarningsEnum.PurseAlterTypeEnum.OUT) {
                // 限时明细的核销在仓储层同一事务内完成: 加行锁读取 ext, 按到期时间升序核销并回写 term_amount/ext
                rows = accountPurseRepository.subAccountPurseAmount(query, req.getAmount(), relateAward, purseType);
            }
            // 出账须命中的行数: 计入总账户的科目同条 UPDATE 连带扣 TOTAL 行, 两行都要过守卫
            int expectRows = earningAlterType == EarningsEnum.PurseAlterTypeEnum.OUT && purseType.isTotalRelation() ? 2 : 1;
            // 命中行数不足 = 账户不存在 或 出账守卫(amount >= 扣款额)不成立, 必须抛异常回滚;
            // 出账只命中 1 行(科目余额不足而 TOTAL 足)时仅 TOTAL 被扣, 同样视为余额不足
            ThrowsException.isTrue(rows < expectRows && exception, BaseErrorCode.CUSTOM, StrUtil.format("账户余额不足或账户不存在, accountId={}, accountType={}, purseType={}, amount={}",
                                req.getAccountId(), req.getAccountType(), purseType, req.getAmount().getCent()));

            AccountPurseAlterRecordVO recordVO = accountPurseAlterRecordAssembler.req2VO(req);
            recordVO.setEarningAlterType(earningAlterType);
            recordVOList.add(recordVO);
        }
        saveAccountPurseAlterRecord(recordVOList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAccountPurseAlterRecord(List<AccountPurseAlterRecordVO> accountPurseAlterRecords) {
        accountPurseAlterRecords.forEach(record -> {
            if (StrUtil.isBlank(record.getRemark())) {
                record.setRemark(record.getAlterType().getValue());
            }
        });
        accountPurseRepository.saveAccountPurseAlterRecord(accountPurseAlterRecords);
    }

    @Override
    public Page<AccountPurseAlterRecordVO> queryAccountPurseAlterRecords(AccountPurseAlterRecordQuery req) {
        Page<AccountPurseAlterRecordVO> page = accountPurseRepository.queryAccountPurseAlterRecords(req);
        page.getRecords().forEach(this::fillRecordDisplay);
        return page;
    }

    @Override
    public Page<AccountPurseAlterRecordVO> queryChannelRollOutRecords(AccountPurseAlterRecordQuery req) {
        Page<AccountPurseAlterRecordVO> page = accountPurseRepository.queryChannelRollOutRecords(req);
        page.getRecords().forEach(this::fillRecordDisplay);
        return page;
    }

    /**
     * 非资金科目流水的出参口径: 商品位放大金额并回填席位数, 算力/上链次数回填整型并清空金额
     *
     * <p>商品位在库中按 <b>1 席 = 1 分</b> 存储, 展示口径按 "<b>100 分 = 1 席</b>" (1.0 = 1 个):
     * amount 放大 100 倍 (1 席存 1 分 → 出参 100 分 = "1.00"), 同时 seatNum 保留原始个数;
     * 金额为空语义时 seatNum 记 0, amount 保持空不变。</p>
     *
     * <p>算力在库中按 <b>1 分槽位 = 1 个算力</b> 存储, 出参只下发整型 {@code computingNum}
     * 并清空 {@code amount}, 避免算力值被误读为人民币金额。</p>
     *
     * <p>上链次数在库中按 <b>1 分槽位 = 1 次</b> 存储, 出参只下发整型 {@code timesNum}
     * 并清空 {@code amount}, 避免次数被误读为人民币金额。</p>
     *
     * <p>资金科目流水原样返回。</p>
     *
     * @param record 变动记录, 原地填充
     */
    private void fillRecordDisplay(AccountPurseAlterRecordVO record) {
        if (record == null || record.getPurseType() == null) {
            return;
        }
        Money amount = record.getAmount();
        switch (record.getPurseType()) {
            case GOODS_SEAT -> {
                if (Money.isNull(amount)) {
                    record.setSeatNum(0);
                    return;
                }
                long seatCent = amount.getCent();
                record.setSeatNum(Math.toIntExact(seatCent));
                record.setAmount(Money.of(seatCent * 100));
            }
            case COMPUTING -> {
                record.setComputingNum(Money.isNull(amount) ? 0L : amount.getCent());
                record.setAmount(null);
            }
            case BLOCK_CHAIN -> {
                record.setTimesNum(Money.isNull(amount) ? 0 : Math.toIntExact(amount.getCent()));
                record.setAmount(null);
            }
            default -> {
                // 资金科目流水保持原样
            }
        }
    }

    @Override
    public AccountPurseAlterRecordVO queryMaxAmount(AccountPurseAlterRecordQuery req) {
        req.addDescSortField("amount");
        req.resetQuerySingle();

        // 只取首条, 分页壳里的 total 用不上
        return CollUtil.getFirst(queryAccountPurseAlterRecords(req).getRecords());
    }

    @Override
    public TotalSupplierSettleDataRes querySupplierSettleData() {
        TotalSupplierSettleDataRes data = new TotalSupplierSettleDataRes();
        data.setTotalSettle(accountPurseRepository.querySupplierTotalSettle());
        data.setSellAfter(accountPurseRepository.querySupplierSellAfter());
        return data;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanExpiredTermAmount() {
        return accountPurseRepository.cleanExpiredTermAmount();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addAmountWithTerm(AccountPurseAlterRecordReq... reqs) {
        doPurseAmount(true, true, EarningsEnum.PurseAlterTypeEnum.IN, reqs);
    }

    /**
     * 冻结科目动账动作
     */
    private enum FrozenOp {
        /** 冻结: amount 划入 frozenAmount, 总额不变 */
        FREEZE,
        /** 扣冻结: frozenAmount 真实出账 */
        SUB_FROZEN,
        /** 解冻: frozenAmount 划回 amount, 总额不变 */
        UNFREEZE
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void freezeAmount(AccountPurseAlterRecordReq... reqs) {
        doPurseFrozen(true, FrozenOp.FREEZE, reqs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void subFrozenAmount(AccountPurseAlterRecordReq... reqs) {
        doPurseFrozen(true, FrozenOp.SUB_FROZEN, reqs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeAmount(AccountPurseAlterRecordReq... reqs) {
        doPurseFrozen(true, FrozenOp.UNFREEZE, reqs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refundByBizNo(String bizNo) {
        if (StrUtil.isBlank(bizNo)) {
            return;
        }
        List<AccountPurseAlterRecordVO> deductList = listRecordsByBizNoAndTypes(bizNo,
                List.of(PurseEnum.AlterType.ORDER_PAY_DEDUCT));
        if (CollUtil.isEmpty(deductList)) {
            return;
        }
        // 已返还的科目幂等跳过, 兜住取消与超时关单双路径重复触发 (返还类型币种合并后按科目+类型对齐)
        List<AccountPurseAlterRecordVO> refunded = listRecordsByBizNoAndTypes(bizNo,
                List.of(PurseEnum.AlterType.ORDER_PAY_REFUND));
        for (AccountPurseAlterRecordVO deduct : deductList) {
            PurseEnum.AlterType refundType = deduct.getAlterType().deductRefundPair();
            ThrowsException.isNull(refundType, BaseErrorCode.PARAM, "扣款流水缺返还配对类型: " + deduct.getAlterType());
            boolean refundedAlready = refunded.stream()
                    .anyMatch(r -> r.getPurseType() == deduct.getPurseType() && r.getAlterType() == refundType);
            if (refundedAlready) {
                log.warn("组合支付扣款返还重复请求已跳过 bizNo={} purseType={} alterType={}", bizNo, deduct.getPurseType(), refundType);
                continue;
            }
            refundAddAmount(buildRefundReq(deduct, refundType));
        }
    }

    /**
     * 按业务单号与流水类型集查动账流水
     *
     * @param bizNo 业务单号 (joinRecordKey)
     * @param types 流水类型集
     * @return 命中流水列表, 永不为 null
     */
    private List<AccountPurseAlterRecordVO> listRecordsByBizNoAndTypes(String bizNo, List<PurseEnum.AlterType> types) {
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setJoinRecordKey(bizNo);
        query.setAlterTypeList(types);
        query.setNonPaged(true);
        return accountPurseRepository.queryAccountPurseAlterRecords(query).getRecords();
    }

    /**
     * 由扣款流水构建同源返还动账明细
     *
     * @param record    扣款流水 (作用域三要素与金额来源)
     * @param alterType 返还语义类型
     * @return 动账明细
     */
    private AccountPurseAlterRecordReq buildRefundReq(AccountPurseAlterRecordVO record, PurseEnum.AlterType alterType) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(record.getAccountId());
        req.setAccountType(record.getAccountType());
        req.setPurseType(record.getPurseType());
        req.setAmount(record.getAmount());
        req.setAlterType(alterType);
        req.setJoinRecordKey(record.getJoinRecordKey());
        return req;
    }

    /**
     * 冻结科目动账骨架
     *
     * <p>与 {@link #doPurseAmount} 同构: 逐条动账 + 行数守卫 + 统一落流水。
     * 流水进账/出账口径按 {@code amount} 列方向: 冻结/扣冻结为出账, 解冻为进账。</p>
     *
     * @param exception 命中行数不足是否抛异常
     * @param op        冻结动账动作
     * @param reqs      动账明细, 每条必带 accountId / accountType / purseType
     * @throws IllegalArgumentException 任一明细缺作用域三要素时抛出
     * @throws BusinessException       任一明细命中行数不足且 exception 为 true 时抛出并回滚
     */
    private void doPurseFrozen(boolean exception, FrozenOp op, AccountPurseAlterRecordReq[] reqs) {
        if (ArrayUtil.isEmpty(reqs)) {
            return;
        }
        List<AccountPurseAlterRecordVO> recordVOList = new ArrayList<>();
        for (AccountPurseAlterRecordReq req : reqs) {
            PurseEnum.Type purseType = req.getPurseType();
            // 动账作用域三要素缺一不可: 任一为空都会让 getLw 少拼一个 WHERE 条件, 扩大动账范围
            if (req.getAccountId() == null || req.getAccountType() == null || purseType == null) {
                throw new IllegalArgumentException(
                        "冻结动账作用域不完整, 拒绝执行: accountId=" + req.getAccountId()
                                + ", accountType=" + req.getAccountType() + ", purseType=" + purseType);
            }
            AccountPurseQuery query = new AccountPurseQuery();
            query.setAccountId(req.getAccountId());
            query.setAccountType(req.getAccountType());
            query.setPurseType(purseType);

            int rows = switch (op) {
                case FREEZE -> accountPurseRepository.freezeAccountPurseAmount(query, req.getAmount(), purseType);
                case SUB_FROZEN -> accountPurseRepository.subFrozenAccountPurseAmount(query, req.getAmount(), purseType);
                case UNFREEZE -> accountPurseRepository.unfreezeAccountPurseAmount(query, req.getAmount(), purseType);
            };
            // 扣冻结须命中的行数: 计入总账户的科目同事务连带扣 TOTAL 行, 两行都要过守卫
            int expectRows = op == FrozenOp.SUB_FROZEN && purseType.isTotalRelation() ? 2 : 1;
            ThrowsException.isTrue(rows < expectRows && exception, BaseErrorCode.CUSTOM, StrUtil.format("账户冻结额不足或账户不存在, accountId={}, accountType={}, purseType={}, amount={}",
                    req.getAccountId(), req.getAccountType(), purseType, req.getAmount().getCent()));

            EarningsEnum.PurseAlterTypeEnum earningAlterType = op == FrozenOp.UNFREEZE
                    ? EarningsEnum.PurseAlterTypeEnum.IN : EarningsEnum.PurseAlterTypeEnum.OUT;
            AccountPurseAlterRecordVO recordVO = accountPurseAlterRecordAssembler.req2VO(req);
            recordVO.setEarningAlterType(earningAlterType);
            recordVOList.add(recordVO);
        }
        saveAccountPurseAlterRecord(recordVOList);
    }
}
