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
                final Money[] amount = {req.getAmount()};
                List<TermAmountVO> termAmountList = new ArrayList<>();
                if (purseType.isHasTerm()) {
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
            // 出账守卫(amount >= 扣款额)不成立, 必须抛异常回滚, 否则流水已落而余额未动;
            ThrowsException.isTrue(rows > 0 && exception, BaseErrorCode.CUSTOM, StrUtil.format("账户余额不足或账户不存在, accountId={}, accountType={}, purseType={}, amount={}",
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
     * 非资金科目流水的出参口径: 商品位放大金额并回填席位数, 算力回填整型并清空金额
     *
     * <p>商品位在库中按 <b>1 席 = 1 分</b> 存储, 展示口径按 "<b>100 分 = 1 席</b>" (1.0 = 1 个):
     * amount 放大 100 倍 (1 席存 1 分 → 出参 100 分 = "1.00"), 同时 seatNum 保留原始个数;
     * 金额为空语义时 seatNum 记 0, amount 保持空不变。</p>
     *
     * <p>算力在库中按 <b>1 分槽位 = 1 个算力</b> 存储, 出参只下发整型 {@code computingNum}
     * 并清空 {@code amount}, 避免算力值被误读为人民币金额。</p>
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
    public void rechargeWithGift(Long accountId, PurseEnum.User accountType, PurseEnum.Type purseType,
                                  Money baseAmount, Money giftAmount, Integer validityHours,
                                  PurseEnum.AlterType alterType, String joinRecordKey, String remark) {
        // 参数校验
        ThrowsException.isNull(accountId, BaseErrorCode.PARAM, "账户ID不能为空");
        ThrowsException.isNull(accountType, BaseErrorCode.PARAM, "账户类型不能为空");
        ThrowsException.isNull(purseType, BaseErrorCode.PARAM, "钱包类型不能为空");
        ThrowsException.isNull(alterType, BaseErrorCode.PARAM, "变动类型不能为空");

        Money base = Money.isNull(baseAmount) ? Money.ZERO : baseAmount;
        Money gift = Money.isNull(giftAmount) ? Money.ZERO : giftAmount;

        ThrowsException.isTrue(!base.add(gift).greaterThan(Money.ZERO),
                BaseErrorCode.PARAM, "充值金额必须大于0");

        // 基础金额充值 (永久有效)
        if (base.greaterThan(Money.ZERO)) {
            AccountPurseAlterRecordReq baseReq = new AccountPurseAlterRecordReq();
            baseReq.setAccountId(accountId);
            baseReq.setAccountType(accountType);
            baseReq.setPurseType(purseType);
            baseReq.setAmount(base);
            baseReq.setAlterType(alterType);
            baseReq.setJoinRecordKey(joinRecordKey);
            baseReq.setRemark(remark);
            baseReq.setExpire(null); // 永久有效
            addAmount(baseReq);
        }

        // 赠送金额充值 (限时有效)
        if (gift.greaterThan(Money.ZERO)) {
            TermAmountVO termAmountVO = null;
            if (validityHours != null && validityHours > 0) {
                termAmountVO = new TermAmountVO();
                termAmountVO.setType(PurseEnum.TermType.GIFT);
                termAmountVO.setTime(LocalDateTime.now().plusHours(validityHours));
                termAmountVO.setAmount(gift);
                termAmountVO.setTotalAmount(gift);
            }

            AccountPurseAlterRecordReq giftReq = new AccountPurseAlterRecordReq();
            giftReq.setAccountId(accountId);
            giftReq.setAccountType(accountType);
            giftReq.setPurseType(purseType);
            giftReq.setAmount(Money.ZERO); // 赠送金额不计入普通amount，只走termAmount
            giftReq.setAlterType(alterType);
            giftReq.setJoinRecordKey(joinRecordKey);
            giftReq.setRemark(remark + "(赠送)");
            giftReq.setExpire(termAmountVO);
            addAmount(giftReq);
        }
    }
}
