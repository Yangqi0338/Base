package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.CciCommissionApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.WithdrawRepository;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PlatformPurseUserQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.TotalSupplierSettleDataRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PlatformPurseSummaryVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PlatformPurseUserVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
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
    private final CciCommissionApi cciCommissionApi;
    private final AccountApi accountApi;
    private final WithdrawRepository withdrawRepository;

    @Override
    public void addAccountPurse(List<AddAccountPurseReq> req) {
        accountPurseRepository.addAccountPurse(req);
    }

    @Override
    public List<AccountPurseVO> queryAccountPurse(AccountPurseQuery req) {
        if (req.getAccountType() == null) {
            req.setAccountType(PurseEnum.User.getByRole(SecurityUtils.getIdentity()));
        }
        List<AccountPurseVO> purseList = accountPurseRepository.queryAccountPurse(req);
        purseList.forEach(this::fillSeatNum);
        purseList.forEach(this::fillComputingNum);
        PurseEnum.User accountType = req.getAccountType();
        purseList.forEach(purse -> fillWithdrawStats(purse, accountType));
        purseList.forEach(this::fillCciUsedAmount);
        return purseList;
    }

    @Override
    public PlatformPurseSummaryVO queryPlatformPurseSummary(PurseEnum.Type purseType) {
        // 平台端汇总仅开放余额/CCI 两科目, 其余科目无业务口径
        ThrowsException.isTrue(purseType != PurseEnum.Type.BALANCE && purseType != PurseEnum.Type.CCI,
                BaseErrorCode.PARAM, "平台钱包汇总仅支持余额与CCI科目");
        PlatformPurseSummaryVO summary = new PlatformPurseSummaryVO();
        summary.setPurseType(purseType);
        summary.setTotalAmount(accountPurseRepository.sumPurseAmount(purseType));
        // 待入账金额口径: 分佣记录表 state=WAIT_ENTRY 的金额合计 (跨域读经 facade, 平台级=全部用户)
        summary.setPendingEntryAmount(cciCommissionApi.sumPendingCommission(purseType, null));
        return summary;
    }

    @Override
    public Page<PlatformPurseUserVO> queryPlatformPurseUserPage(PlatformPurseUserQuery req) {
        // 平台端列表仅开放余额/CCI 两科目, 其余科目无业务口径 (对齐 queryPlatformPurseSummary)
        ThrowsException.isTrue(req.getPurseType() != PurseEnum.Type.BALANCE && req.getPurseType() != PurseEnum.Type.CCI,
                BaseErrorCode.PARAM, "平台钱包用户列表仅支持余额与CCI科目");
        Page<AccountPurseVO> accountPage = accountPurseRepository.queryPlatformPurseUserPage(req);
        // 可提现金额=账户余额: AccountPurseVO.amount 与出参 balanceAmount 字段名不同, 转换前按行序快照
        List<Money> amounts = accountPage.getRecords().stream().map(AccountPurseVO::getAmount).toList();
        Page<PlatformPurseUserVO> page = TransferUtils.transferPage(accountPage, PlatformPurseUserVO.class);
        List<PlatformPurseUserVO> rows = page.getRecords();
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setBalanceAmount(amounts.get(i));
        }
        List<Long> accountIds = rows.stream().map(PlatformPurseUserVO::getAccountId)
                .filter(Objects::nonNull).distinct().toList();
        if (!accountIds.isEmpty()) {
            fillSettledAndUserInfo(req.getPurseType(), accountIds, rows);
        }
        page.setRecords(rows);
        return page;
    }

    /**
     * 回填用户列表行的累计结算金额与昵称/头像
     *
     * <p>累计结算金额口径为分佣记录表 state=ENTERED 按账号分组的金额合计, 无已入账记录缺省 0;
     * 昵称/头像跨域批量取账号资料, 查询失败降级为不带昵称 (对齐提现列表申请人回填口径)</p>
     *
     * @param purseType  钱包科目 (累计结算金额的分佣科目)
     * @param accountIds 本页账号ID集
     * @param rows       列表行, 原地填充
     */
    private void fillSettledAndUserInfo(PurseEnum.Type purseType, List<Long> accountIds, List<PlatformPurseUserVO> rows) {
        // 累计结算金额: 已入账 (ENTERED) 分佣按账号分组合计 (跨域读经 facade)
        Map<Long, Money> settledMap = cciCommissionApi.listEnteredCommission(purseType, accountIds);
        // 昵称/头像: 跨域批量取账号资料, 失败降级为不带昵称
        Map<Long, AccountGroupVO> accountMap = new HashMap<>();
        try {
            for (AccountGroupVO account : accountApi.accounts(null, accountIds)) {
                accountMap.put(account.getId(), account);
            }
        } catch (Exception e) {
            log.error("平台钱包用户列表账号资料查询失败, 降级为不带昵称, accountIds={}", accountIds, e);
        }
        for (PlatformPurseUserVO row : rows) {
            Money settled = settledMap.get(row.getAccountId());
            row.setSettledAmount(settled == null ? Money.ZERO : settled);
            AccountGroupVO account = accountMap.get(row.getAccountId());
            if (account != null) {
                row.setNickname(account.getNickname());
                row.setHead(account.getHead());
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
     * 回填钱包的待入账/提现中/已提现金额
     *
     * <p>待入账口径为分佣记录表 state=WAIT_ENTRY 的金额合计 (跨域读经 facade, 余额科目 sum 余额奖励、
     * CCI 科目 sum CCI 奖励, 按当前账户过滤); 提现中/已提现口径为转出申请审核状态 AUDITING/SUCCESS
     * 的申请金额合计, 不扣手续费, 无记录返回 0; 仅余额科目回填三个金额, CCI 科目仅回填待入账
     * (CCI 无提现场景), 其余科目不外露。</p>
     *
     * @param purseVO    账户视图, 原地填充
     * @param accountType 客户类型 (转出申请查询条件)
     */
    private void fillWithdrawStats(AccountPurseVO purseVO, PurseEnum.User accountType) {
        if (purseVO == null || purseVO.getPurseType() == null || purseVO.getAccountId() == null) {
            return;
        }
        switch (purseVO.getPurseType()) {
            case BALANCE -> {
                purseVO.setPendingEntryAmount(cciCommissionApi.sumPendingCommission(PurseEnum.Type.BALANCE, purseVO.getAccountId()));
                purseVO.setWithdrawAuditingAmount(withdrawRepository.sumRollOutApplyAmount(
                        purseVO.getAccountId(), accountType, PurseEnum.Type.BALANCE, List.of(AuditEnum.State.AUDITING)));
                purseVO.setWithdrawPassedAmount(withdrawRepository.sumRollOutApplyAmount(
                        purseVO.getAccountId(), accountType, PurseEnum.Type.BALANCE, List.of(AuditEnum.State.SUCCESS)));
            }
            case CCI -> purseVO.setPendingEntryAmount(cciCommissionApi.sumPendingCommission(PurseEnum.Type.CCI, purseVO.getAccountId()));
            default -> {
                // 其余科目无待入账与提现概念, 三金额不外露
            }
        }
    }

    /**
     * 回填 CCI 账户的已使用金额
     *
     * <p>统计方向为支出, 口径为累计入账总额减当前余额 ({@code totalAmount - amount}):
     * CCI 出账 (转赠转出/组合支付扣款) 只扣余额不动累计入账, 返还入账只加余额不加累计入账,
     * 两者相减即净支出; 冻结中的金额在冻结期间暂计入, 解冻/扣款后归位; 非 CCI 科目保持 null。</p>
     *
     * @param purseVO 账户视图, 原地填充
     */
    private void fillCciUsedAmount(AccountPurseVO purseVO) {
        if (purseVO == null || purseVO.getPurseType() != PurseEnum.Type.CCI) {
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
                List.of(PurseEnum.AlterType.CCI_ORDER_PAY_DEDUCT, PurseEnum.AlterType.BALANCE_PAY_DEDUCT));
        if (CollUtil.isEmpty(deductList)) {
            return;
        }
        // 已返还的科目幂等跳过, 兜住取消与超时关单双路径重复触发
        List<AccountPurseAlterRecordVO> refunded = listRecordsByBizNoAndTypes(bizNo,
                List.of(PurseEnum.AlterType.CCI_ORDER_PAY_REFUND, PurseEnum.AlterType.BALANCE_PAY_REFUND));
        List<PurseEnum.AlterType> refundedTypes = refunded.stream()
                .map(AccountPurseAlterRecordVO::getAlterType)
                .toList();
        for (AccountPurseAlterRecordVO deduct : deductList) {
            PurseEnum.AlterType refundType = deduct.getAlterType().deductRefundPair();
            ThrowsException.isNull(refundType, BaseErrorCode.PARAM, "扣款流水缺返还配对类型: " + deduct.getAlterType());
            if (refundedTypes.contains(refundType)) {
                log.warn("组合支付扣款返还重复请求已跳过 bizNo={} alterType={}", bizNo, refundType);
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
