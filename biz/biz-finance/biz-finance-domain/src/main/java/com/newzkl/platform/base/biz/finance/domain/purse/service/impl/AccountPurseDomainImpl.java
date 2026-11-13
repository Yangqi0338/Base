package com.newzkl.platform.base.biz.finance.domain.purse.service.impl;

import com.newzkl.platform.base.biz.finance.model.purse.vo.TermAmountVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseRepository;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.assembler.AccountPurseAlterRecordAssembler;
import com.newzkl.platform.base.biz.finance.model.purse.req.*;
import com.newzkl.platform.base.biz.finance.model.purse.res.BatchQueryAccountPurseRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.TotalSupplierSettleDataRes;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * @author niu
 * @description: 客户账户服务接口实现
 * @date 2023/12/18 15:27
 */
@RequiredArgsConstructor
@Service
public class AccountPurseDomainImpl implements AccountPurseDomain {

    private final AccountPurseRepository accountPurseRepository;
    private final AccountPurseAlterRecordAssembler accountPurseAlterRecordAssembler;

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
        purseList.forEach(this::fillChainSlots);
        return purseList;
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
        purseVO.setAmount(null);
        purseVO.setTotalAmount(null);
    }

    /**
     * 回填链账户双槽位, 拆分基础次数与赠送次数出参
     *
     * <p>链账户在库中按 <b>1 分 = 1 次</b> 存储, amount 列记基础+赠送总次数 (扣减守卫按全额):
     * 出参口径拆槽 —— {@code amount} 只保留基础次数, 赠送次数放 {@code termAmount},
     * 可用上链次数 = 基础次数 + 赠送次数; 非链账户账户保持原样。</p>
     *
     * @param purseVO 账户视图, 原地填充
     */
    private void fillChainSlots(AccountPurseVO purseVO) {
        if (purseVO == null || purseVO.getPurseType() != PurseEnum.Type.BLOCK_CHAIN) {
            return;
        }
        Money termAmount = purseVO.getTermAmount();
        if (Money.isNull(termAmount) || !termAmount.greaterThanZero()) {
            purseVO.setTermAmount(Money.ZERO);
            return;
        }
        Money amount = purseVO.getAmount();
        if (!Money.isNull(amount) && amount.greaterThan(termAmount)) {
            purseVO.setAmount(amount.subtract(termAmount));
        } else {
            // 异常数据兜底 (赠送 >= 总余额理论上不该出现): 全按赠送展示, 基础记 0
            purseVO.setAmount(Money.ZERO);
            purseVO.setTermAmount(amount);
        }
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
            // 期限槽位承担部分: OUT 为先扣期限后扣基础的拆分结果, IN 为返还时回补期限槽位的量
            List<TermAmountVO> termAmountList = new ArrayList<>();
            TermAmountVO slotExpire = req.getExpire();
            if (earningAlterType == EarningsEnum.PurseAlterTypeEnum.IN) {
                // 链账户返还: 未显式携带限期时按原扣次流水的赠送部分对称回补 (先赠后基)
                if (PurseEnum.Type.BLOCK_CHAIN == purseType && slotExpire == null && StrUtil.isNotBlank(req.getJoinRecordKey())) {
                    slotExpire = chainRefundExpire(req);
                }
                rows = accountPurseRepository.addAccountPurseAmount(query, req.getAmount(), relateAward, purseType, slotExpire);
            } else if (earningAlterType == EarningsEnum.PurseAlterTypeEnum.OUT) {
                final Money[] amount = {req.getAmount()};
                if (PurseEnum.Type.BLOCK_CHAIN == purseType) {
                    // 链账户双槽位: 先扣赠送槽 (termAmount) 余量落基础槽, 期限部分按列现值取小;
                    // ext.expireTimes 无写入路径, 不走期限块拆分, amount 守卫按全额
                    AccountPurseVO purse = CollUtil.getFirst(accountPurseRepository.queryAccountPurse(query));
                    if (purse != null && !Money.isNull(purse.getTermAmount()) && purse.getTermAmount().greaterThanZero()) {
                        Money termPart = amount[0].greaterThan(purse.getTermAmount()) ? purse.getTermAmount() : amount[0];
                        TermAmountVO termChunk = new TermAmountVO();
                        termChunk.setAmount(termPart);
                        termAmountList = List.of(termChunk);
                    }
                } else if (purseType.isHasTerm()) {
                    termAmountList = accountPurseRepository.getTermAmount(query);
                    final boolean[] isBreak = {false};
                    termAmountList.removeIf(vo-> {
                        Money termAmount = vo.getAmount();
                        if (amount[0].greaterThan(termAmount)) {
                            amount[0] = amount[0].subtract(termAmount);
                        }else {
                            isBreak[0] = true;
                        }
                        return isBreak[0];
                    });
                }
                rows = accountPurseRepository.subAccountPurseAmount(query, amount[0], relateAward, purseType, termAmountList);
            }
            // 出账须命中的行数: 计入总账户的科目同条 UPDATE 连带扣 TOTAL 行, 两行都要过守卫
            int expectRows = earningAlterType == EarningsEnum.PurseAlterTypeEnum.OUT && purseType.isTotalRelation() ? 2 : 1;
            // 命中行数不足 = 账户不存在 或 出账守卫(amount >= 扣款额)不成立, 必须抛异常回滚;
            // 出账只命中 1 行(科目余额不足而 TOTAL 足)时仅 TOTAL 被扣, 同样视为余额不足
            ThrowsException.isTrue(rows < expectRows && exception, BaseErrorCode.CUSTOM, StrUtil.format("账户余额不足或账户不存在, accountId={}, accountType={}, purseType={}, amount={}",
                                req.getAccountId(), req.getAccountType(), purseType, req.getAmount().getCent()));

            AccountPurseAlterRecordVO recordVO = accountPurseAlterRecordAssembler.req2VO(req);
            recordVO.setEarningAlterType(earningAlterType);
            // 双槽位拆条: 动账跨基础/赠送槽时按槽位各落一条, 赠送部分用配对流水类型, 两条共用业务单号;
            // OUT 的赠送部分 = 期限块合计, IN 的赠送部分 = 限期入账量
            Money slotPart = Money.ZERO;
            if (earningAlterType == EarningsEnum.PurseAlterTypeEnum.IN) {
                if (slotExpire != null && slotExpire.getAmount() != null) {
                    slotPart = slotExpire.getAmount();
                }
            } else {
                for (TermAmountVO termChunk : termAmountList) {
                    if (termChunk.getAmount() != null) {
                        slotPart = slotPart.add(termChunk.getAmount());
                    }
                }
            }
            PurseEnum.AlterType slotType = req.getAlterType().giftPair();
            if (slotType != null && slotPart.greaterThanZero()) {
                recordVO.setAmount(req.getAmount().subtract(slotPart));
                recordVOList.add(recordVO);
                AccountPurseAlterRecordVO slotVO = accountPurseAlterRecordAssembler.req2VO(req);
                slotVO.setEarningAlterType(earningAlterType);
                slotVO.setAlterType(slotType);
                slotVO.setAmount(slotPart);
                recordVOList.add(slotVO);
            } else {
                recordVOList.add(recordVO);
            }
        }
        saveAccountPurseAlterRecord(recordVOList);
    }

    /**
     * 组装链账户返还的赠送槽回补限期对象
     *
     * <p>按同一业务单号的原扣次赠送流水 (BLOCKCHAIN_DEDUCT_GIFT) 合计回补量, 上限为本次返还量,
     * 与扣减的先赠后基逆序对称; 无赠送流水返回 null, 全量回补基础槽</p>
     *
     * @param req 返还动账请求 (joinRecordKey 关联原扣次业务单号)
     * @return 限期对象, 无赠送槽回补量返回 null
     */
    private TermAmountVO chainRefundExpire(AccountPurseAlterRecordReq req) {
        AccountPurseAlterRecordQuery giftQuery = new AccountPurseAlterRecordQuery();
        giftQuery.setAccountId(req.getAccountId());
        giftQuery.setAccountType(req.getAccountType());
        giftQuery.setPurseType(PurseEnum.Type.BLOCK_CHAIN);
        giftQuery.setAlterTypeList(List.of(PurseEnum.AlterType.BLOCKCHAIN_DEDUCT_GIFT));
        giftQuery.setJoinRecordKey(req.getJoinRecordKey());
        giftQuery.resetQuerySingle();
        Money giftTotal = Money.ZERO;
        for (AccountPurseAlterRecordVO record : accountPurseRepository.queryAccountPurseAlterRecords(giftQuery).getRecords()) {
            if (record.getAmount() != null) {
                giftTotal = giftTotal.add(record.getAmount());
            }
        }
        if (!giftTotal.greaterThanZero()) {
            return null;
        }
        Money refundPart = req.getAmount().greaterThan(giftTotal) ? giftTotal : req.getAmount();
        TermAmountVO expire = new TermAmountVO();
        expire.setType(PurseEnum.TermType.GIFT);
        expire.setAmount(refundPart);
        expire.setTotalAmount(refundPart);
        return expire;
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
     * 非资金科目流水的出参口径: 商品位放大金额并回填席位数, 算力/上链回填次数整型并清空金额
     *
     * <p>商品位在库中按 <b>1 席 = 1 分</b> 存储, 展示口径按 "<b>100 分 = 1 席</b>" (1.0 = 1 个):
     * amount 放大 100 倍 (1 席存 1 分 → 出参 100 分 = "1.00"), 同时 seatNum 保留原始个数;
     * 金额为空语义时 seatNum 记 0, amount 保持空不变。</p>
     *
     * <p>算力在库中按 <b>1 分槽位 = 1 个算力</b> 存储, 出参只下发整型 {@code computingNum}
     * 并清空 {@code amount}, 避免算力值被误读为人民币金额。</p>
     *
     * <p>上链流水在库中按 <b>1 分槽位 = 1 次</b> 存储, 出参只下发整型 {@code timesNum}
     * 并清空 {@code amount} (对齐算力口径); 槽位来源由流水类型区分 (26/27 基础, 32/33 赠送)。</p>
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
                // 链账户流水: 库中 1 分 = 1 次, 出参只下发次数整型并清空金额
                record.setTimesNum(Money.isNull(amount) ? 0 : Math.toIntExact(amount.getCent()));
                record.setAmount(null);
            }
            default -> {
                // 资金科目流水保持原样
            }
        }
    }

    @Override
    public long countPackagePurchases(Long accountId, PurseEnum.User accountType, List<Long> packageIds) {
        if (accountId == null || accountType == null || CollUtil.isEmpty(packageIds)) {
            return 0L;
        }
        return accountPurseRepository.countPackagePurchases(accountId, accountType, packageIds);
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
}
