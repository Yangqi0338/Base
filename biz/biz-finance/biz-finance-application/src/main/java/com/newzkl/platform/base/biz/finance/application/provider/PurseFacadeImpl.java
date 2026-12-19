package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.AccountAlterRecordRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountAlterRecordRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelBalanceSyncRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.InitFinanceReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAggregateRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseUserRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseUserRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBizNoRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PurseRechargeWithTermRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.SupplierPromiseRpcReq;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.pay.vo.CommitInfoExt;
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PurseUserPageQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AmountDistributionReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PurseUserVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.TermAmountVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Function;

@Slf4j
@Service
public class PurseFacadeImpl implements PurseFacade {

    /**
     * 跳过保证金审核的配置值
     */
    private static final int SKIP_AUDIT = 1;

    @Autowired
    private AccountPurseDomain accountPurseDomain;

    @Autowired
    private AccountPurseConfigDomain accountPurseConfigDomain;

    @Autowired
    private PurseService purseService;

    @Autowired
    private TripartitePurseDomain tripartitePurseDomain;

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void initFinance(InitFinanceReq req) {
        // 供应商账户: 总账户 + 保证金、商品货款结余、营销、商品位、算力
        List<AddAccountPurseReq> addAccountPurseReqs = new ArrayList<>();

        addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.TOTAL));

        if (req.getPurseUser() == PurseEnum.User.SUPPLIER) {
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.PROMISE));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.SUPPLIER_INCOME));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.MARKETING));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.GOODS_SEAT));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.COMPUTING));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.BLOCK_CHAIN));
        }

        if (req.getPurseUser() == PurseEnum.User.CHANNEL || req.getPurseUser() == PurseEnum.User.MMT_CHANNEL) {
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.PURCHASE));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.GOODS_SEAT));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.GOODS_INCOME));
            // 渠道商也可购买上链次数套餐, 建户即带上 BLOCK_CHAIN 科目 (存量户由购买入账兜底补建)
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.BLOCK_CHAIN));
        }

        if (req.getPurseUser() == PurseEnum.User.MEMBER) {
            // C 端会员注册即开余额/CCI 两科目 (CCI 分销组合支付依赖); 存量户由首次动账兜底补建
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.BALANCE));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.CCI));
            // CCI币账户 (应用市场数量型虚拟币) 随会员开户初始化; 存量户由 CCI币入账兜底补建
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.CCI_COIN));
        }

        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(req.getAccountId());
        query.setAccountType(req.getPurseUser());
        List<AccountPurseVO> purseVOList = accountPurseDomain.queryAccountPurse(query);
        if (CollUtil.isNotEmpty(purseVOList)) {
            purseVOList.forEach(purse -> {
                addAccountPurseReqs.removeIf(it ->
                        it.getAccountId().equals(purse.getAccountId()) &&
                                it.getAccountType().equals(purse.getAccountType())
                );
            });
        }

        if (CollUtil.isNotEmpty(addAccountPurseReqs)) {
            accountPurseDomain.addAccountPurse(addAccountPurseReqs);
        }
    }

    @Override
    public void initChannelPurchasePurse(InitFinanceReq req) {
        ThrowsException.isTrue(req.getAccountId() == null || req.getPurseUser() != PurseEnum.User.CHANNEL,
                BaseErrorCode.PARAM, "渠道采购金钱包要求有效的渠道账号");
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(req.getAccountId());
        query.setAccountType(PurseEnum.User.CHANNEL);
        query.setPurseType(PurseEnum.Type.CHANNEL_PURCHASE);
        if (accountPurseDomain.queryAccountPurse(query).isEmpty()) {
            accountPurseDomain.addAccountPurse(List.of(buildAddAccountPurseReq(req, PurseEnum.Type.CHANNEL_PURCHASE)));
        }
    }

    @Override
    public void promiseRecharge(SupplierPromiseRpcReq rpcReq) {
        Long supplierId = rpcReq.getSupplierId();
        Money amount = rpcReq.getAmount();
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(supplierId);
        req.setAccountType(PurseEnum.User.SUPPLIER);
        req.setPurseType(PurseEnum.Type.PROMISE);
        req.setAmount(amount);
        req.setAlterType(PurseEnum.AlterType.SUPPLIER_PROMISE);
        accountPurseDomain.addAmount(req);
    }

    @Override
    public boolean skipPromiseAudit() {
        ConfigSupplierVO config = accountPurseConfigDomain.querySupplierConfig();
        return config != null && Objects.equals(SKIP_AUDIT, config.getSkipPromiseAudit());
    }

    @Override
    public void channelBalanceSync(ChannelBalanceSyncRpcReq rpcReq) {
        Long accountId = rpcReq.getAccountId();
        Money amount = rpcReq.getAmount();
        ThrowsException.isTrue(accountId == null, BaseErrorCode.PARAM, "错误的身份信息");
        if (amount == null || amount.isNull() || amount.isZero()) {
            return;
        }
        AmountDistributionReq req = new AmountDistributionReq();
        req.setAccountId(accountId);
        req.setAmount(amount);
        PlatformResult<Object> result = purseService.channelBalanceSync(req);
        ThrowsException.isFalse(result.isSuccess(), BaseErrorCode.CUSTOM, result.getMessage());
    }

    /**
     * 保证金超出部分退回收益账户
     *
     * <p>端点占位: 退回阈值与触发时机待产品定稿。抛异常而非空实现 —— 空方法会让调用方以为退回成功,
     * 保证金没退、账面却按退了走 = 静默资损</p>
     *
     * @param rpcReq 保证金动账入参(供应商账号ID + 退回金额)
     */
    @Override
    public void refundOverDeposit(SupplierPromiseRpcReq rpcReq) {
        throw new PlatformException(BaseErrorCode.CUSTOM, "保证金退回功能尚未实现");
    }

    @Override
    public AccountTripartitePurseRpcVO queryAccountTripartitePurse(AccountTripartitePurseRpcQuery query) {
        Long accountId = query.getAccountId();
        AccountTripartitePurseVO openAccount = tripartitePurseDomain.queryOpenAccount(accountId);
        AccountTripartitePurseRpcVO rpcVO = new AccountTripartitePurseRpcVO();
        if (openAccount != null) {
            TransferUtils.transfer(openAccount, rpcVO);
            String commitInfo = openAccount.getCommitInfo();
            CommitInfoExt infoExt = JSONUtil.parseObj(commitInfo).get("infoExt", CommitInfoExt.class);
            if (infoExt != null) {
                rpcVO.setHuifuId(infoExt.getHuifuId());
            }
        }
        return rpcVO;
    }

    @Override
    public List<PurseBalanceRpcVO> queryAccountPurse(AccountPurseRpcQuery rpcQuery) {
        List<Long> accountIdList = rpcQuery.getAccountIdList();
        PurseEnum.User purseUser = PurseEnum.User.getByRole(rpcQuery.getIdentity());
        if (CollUtil.isEmpty(accountIdList) || purseUser == null) {
            return new ArrayList<>();
        }
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountIdList(accountIdList);
        query.setAccountType(purseUser);
        query.setPurseTypeList(rpcQuery.getPurseTypeList());
        query.resetQueryList();
        List<AccountPurseVO> purseList = accountPurseDomain.queryAccountPurse(query);

        List<PurseBalanceRpcVO> result = new ArrayList<>();
        for (AccountPurseVO purse : purseList) {
            PurseBalanceRpcVO vo = new PurseBalanceRpcVO();
            vo.setAccountId(purse.getAccountId());
            vo.setPurseType(purse.getPurseType());
            vo.setAmount(purse.getAmount());
            vo.setTotalAmount(purse.getTotalAmount());
            vo.setComputingNum(purse.getComputingNum());
            // 链账户双槽位: 领域层已拆槽, amount=基础次数, termAmount=赠送次数, 可用 = 两者之和
            vo.setTermAmount(purse.getTermAmount());
            vo.setPendingEntryAmount(purse.getPendingEntryAmount());
            vo.setWithdrawAuditingAmount(purse.getWithdrawAuditingAmount());
            vo.setWithdrawPassedAmount(purse.getWithdrawPassedAmount());
            vo.setUsedAmount(purse.getUsedAmount());
            result.add(vo);
        }
        return result;
    }

    /**
     * 根据rpc初始化请求对象构建添加客户账户请求对象集合
     * @param initFinanceReq req
     * @return
     */
    private AddAccountPurseReq buildAddAccountPurseReq(InitFinanceReq initFinanceReq, PurseEnum.Type type) {
        AddAccountPurseReq req = new AddAccountPurseReq();
        TransferUtils.transfer(initFinanceReq, req);
        req.setPurseType(type);
        req.setAccountType(initFinanceReq.getPurseUser());
        return req;
    }

    @Override
    @DistributedLock(key = "'purse:alter:' + #rpcReq.accountId + ':' + #rpcReq.purseType")
    public void purseDeduct(PurseAlterRpcReq rpcReq) {
        if (rpcReq.getPurseType() == PurseEnum.Type.CHANNEL_PURCHASE) {
            deductDispatchChannelPurchase(toAlterRecordReq(rpcReq));
            return;
        }
        ThrowsException.isTrue(existsAlterRecord(rpcReq), BaseErrorCode.REPEAT, "重复的动账请求: " + rpcReq.getBizNo());
        accountPurseDomain.subAmount(toAlterRecordReq(rpcReq));
    }

    private void deductDispatchChannelPurchase(AccountPurseAlterRecordReq req) {
        String orderNo = req.getJoinRecordKey();
        long amount = req.getAmount().getCent();
        ThrowsException.isTrue(orderNo == null || orderNo.isBlank() || amount < 0,
                BaseErrorCode.PARAM, "渠道采购金扣款需要订单号和非负金额");
        AccountPurseAlterRecordVO existing = findAlterRecordByBizNo(req.getAccountId(), req.getAccountType(),
                req.getPurseType(), req.getAlterType(), orderNo, EarningsEnum.PurseAlterTypeEnum.OUT);
        if (existing != null) {
            ThrowsException.isTrue(existing.getAmount().getCent() != amount, BaseErrorCode.REPEAT,
                    "该订单已确认的渠道采购金金额与本次请求不同，订单号 " + orderNo);
            return;
        }
        if (amount == 0) {
            // 零金额也保留确认记录，防止同单改用非零金额发起扣款。
            AccountPurseAlterRecordVO record = TransferUtils.transfer(req, AccountPurseAlterRecordVO.class);
            record.setEarningAlterType(EarningsEnum.PurseAlterTypeEnum.OUT);
            accountPurseDomain.saveAccountPurseAlterRecord(List.of(record));
            return;
        }
        accountPurseDomain.subAmount(req);
    }

    @Override
    @DistributedLock(key = "'purse:alter:' + #rpcReq.accountId + ':' + #rpcReq.purseType")
    public void purseRefund(PurseAlterRpcReq rpcReq) {
        // 幂等: 同业务单号同类型的返还只入账一次, 兜住重放/人工补单/事务重试, 防重复加钱
        if (rpcReq.getBizNo() != null && !rpcReq.getBizNo().isBlank() && existsAlterRecord(rpcReq)) {
            log.warn("钱包返还重复请求已跳过 bizNo={} alterType={}", rpcReq.getBizNo(), rpcReq.getAlterType());
            return;
        }
        // 返还走 refundAddAmount: 加回余额但不计入累计额度, 与出账成对无痕
        accountPurseDomain.refundAddAmount(toAlterRecordReq(rpcReq));
    }

    @Override
    @DistributedLock(key = "'purse:alter:' + #rpcReq.accountId + ':' + #rpcReq.purseType")
    public void purseAdd(PurseAlterRpcReq rpcReq) {
        // 幂等: 同业务单号同类型的收益入账只入账一次, 兜住消费者重试与人工补单, 防重复加钱
        if (rpcReq.getBizNo() != null && !rpcReq.getBizNo().isBlank() && existsAlterRecord(rpcReq)) {
            log.warn("钱包收益入账重复请求已跳过 bizNo={} alterType={}", rpcReq.getBizNo(), rpcReq.getAlterType());
            return;
        }
        // 应用市场奖励科目 (余额/CCI币) 存量账号可能无科目行; 入账前补建, 避免以账户不存在失败
        if (rpcReq.getPurseType() == PurseEnum.Type.CCI_COIN || rpcReq.getPurseType() == PurseEnum.Type.BALANCE) {
            ensureMemberPurse(rpcReq);
        }
        // 收益走 addAmount: 加余额且计入累计额度, 与返还(不计累计)区分口径
        accountPurseDomain.addAmount(toAlterRecordReq(rpcReq));
    }

    @Override
    @DistributedLock(key = "'purse:alter:' + #rpcReq.accountId + ':' + #rpcReq.purseType")
    public void purseFreeze(PurseAlterRpcReq rpcReq) {
        // 幂等: 同业务单号同类型的冻结只允许一次, 兜住重放与重复提交 (分布式锁内查重, 兜住并发窗口)
        ThrowsException.isTrue(existsAlterRecord(rpcReq), BaseErrorCode.REPEAT, "重复的动账请求: " + rpcReq.getBizNo());
        accountPurseDomain.freezeAmount(toAlterRecordReq(rpcReq));
    }

    @Override
    @DistributedLock(key = "'purse:alter:' + #rpcReq.accountId + ':' + #rpcReq.purseType")
    public void purseDeductFrozen(PurseAlterRpcReq rpcReq) {
        // 幂等: 同业务单号同类型的扣冻结只允许一次, 兜住支付回调重放与人工补单
        ThrowsException.isTrue(existsAlterRecord(rpcReq), BaseErrorCode.REPEAT, "重复的动账请求: " + rpcReq.getBizNo());
        accountPurseDomain.subFrozenAmount(toAlterRecordReq(rpcReq));
    }

    @Override
    @DistributedLock(key = "'purse:alter:' + #rpcReq.accountId + ':' + #rpcReq.purseType")
    public void purseUnfreeze(PurseAlterRpcReq rpcReq) {
        // 幂等: 同业务单号同类型的解冻只返还一次, 兜住取消/关单重复触发
        if (rpcReq.getBizNo() != null && !rpcReq.getBizNo().isBlank() && existsAlterRecord(rpcReq)) {
            log.warn("钱包解冻重复请求已跳过 bizNo={} alterType={}", rpcReq.getBizNo(), rpcReq.getAlterType());
            return;
        }
        accountPurseDomain.unfreezeAmount(toAlterRecordReq(rpcReq));
    }

    @Override
    @DistributedLock(key = "'purse:alter:bizNo:' + #rpcReq.bizNo")
    public void purseRefundByBizNo(PurseBizNoRpcQuery rpcReq) {
        ThrowsException.isTrue(rpcReq == null || StrUtil.isBlank(rpcReq.getBizNo()),
                BaseErrorCode.PARAM, "业务单号不能为空");
        accountPurseDomain.refundByBizNo(rpcReq.getBizNo());
    }

    @Override
    public void purseRechargeWithTerm(PurseRechargeWithTermRpcReq rpcReq) {
        // 参数校验
        ThrowsException.isTrue(rpcReq == null || rpcReq.getAccountId() == null || rpcReq.getIdentity() == null
                || rpcReq.getAlterType() == null, BaseErrorCode.PARAM, "钱包充值参数不完整");
        PurseEnum.User purseUser = PurseEnum.User.getByRole(rpcReq.getIdentity());
        ThrowsException.isTrue(purseUser == null, BaseErrorCode.PARAM, "不支持的账户身份: " + rpcReq.getIdentity());

        Money realAmount = Money.isNull(rpcReq.getAmount()) ? Money.ZERO : rpcReq.getAmount();
        ThrowsException.isTrue(!realAmount.greaterThan(Money.ZERO) && CollUtil.isEmpty(rpcReq.getTermAmounts()),
                BaseErrorCode.PARAM, "充值金额必须大于0");

        // 根据 alterType 自动推断 purseType
        PurseEnum.Type purseType = inferPurseType(rpcReq.getAlterType(), purseUser);
        ThrowsException.isTrue(purseType == null, BaseErrorCode.PARAM,
                "无法从 alterType 推断钱包科目: " + rpcReq.getAlterType());

        // 真实余额充值 (永久有效)
        if (realAmount.greaterThan(Money.ZERO)) {
            // 幂等检查
            if (rpcReq.getBizNo() != null && !rpcReq.getBizNo().isBlank()
                    && existsAlterRecordByBizNo(rpcReq.getAccountId(), purseUser, purseType,
                    rpcReq.getAlterType(), rpcReq.getBizNo())) {
                log.warn("钱包真实充值重复请求已跳过 bizNo={} alterType={}", rpcReq.getBizNo(), rpcReq.getAlterType());
                return;
            }

            AccountPurseAlterRecordReq realReq = new AccountPurseAlterRecordReq();
            realReq.setAccountId(rpcReq.getAccountId());
            realReq.setAccountType(purseUser);
            realReq.setPurseType(purseType);
            realReq.setAmount(realAmount);
            realReq.setAlterType(rpcReq.getAlterType());
            realReq.setJoinRecordKey(rpcReq.getBizNo());
            realReq.setRemark(rpcReq.getRemark());
            realReq.setExpire(null); // 永久有效
            accountPurseDomain.addAmountWithTerm(realReq);
        }

        // 限时赠送余额充值
        if (CollUtil.isNotEmpty(rpcReq.getTermAmounts())) {
            for (int i = 0; i < rpcReq.getTermAmounts().size(); i++) {
                var rpcTerm = rpcReq.getTermAmounts().get(i);
                if (rpcTerm == null || Money.isNull(rpcTerm.getAmount())
                        || !rpcTerm.getAmount().greaterThan(Money.ZERO)) {
                    continue;
                }

                // 幂等: 限时充值用单独的 bizNo (原 bizNo + term 序号)
                String termBizNo = rpcReq.getBizNo() + "_term_" + i;
                if (existsAlterRecordByBizNo(rpcReq.getAccountId(), purseUser, purseType,
                        rpcReq.getAlterType(), termBizNo)) {
                    log.warn("钱包限时充值重复请求已跳过 bizNo={} alterType={}", termBizNo, rpcReq.getAlterType());
                    continue;
                }

                // RpcVO → VO 转换
                TermAmountVO termAmount = new TermAmountVO();
                termAmount.setType(rpcTerm.getType());
                termAmount.setTime(rpcTerm.getTime());
                termAmount.setAmount(rpcTerm.getAmount());
                termAmount.setTotalAmount(rpcTerm.getTotalAmount());

                AccountPurseAlterRecordReq termReq = new AccountPurseAlterRecordReq();
                termReq.setAccountId(rpcReq.getAccountId());
                termReq.setAccountType(purseUser);
                termReq.setPurseType(purseType);
                termReq.setAmount(Money.ZERO); // 赠送金额不计入真实 amount
                termReq.setAlterType(rpcReq.getAlterType());
                termReq.setJoinRecordKey(termBizNo);
                termReq.setRemark(rpcReq.getRemark() + "(赠送)");
                termReq.setExpire(termAmount);
                accountPurseDomain.addAmountWithTerm(termReq);
            }
        }
    }

    /**
     * 根据动账类型推断钱包科目
     *
     * @param alterType 动账类型
     * @param accountType 账户类型
     * @return 钱包科目, 无法推断时返回 null
     */
    private PurseEnum.Type inferPurseType(PurseEnum.AlterType alterType, PurseEnum.User accountType) {
        if (alterType == null) {
            return null;
        }
        // 根据 alterType 推断 purseType
        return switch (alterType) {
            case COMPUTING_RECHARGE -> PurseEnum.Type.COMPUTING;
            case BLOCKCHAIN_PACKAGE_BUY -> PurseEnum.Type.BLOCK_CHAIN;
            case RECHARGE -> PurseEnum.Type.PURCHASE;
            case GOODS_POSITION_BUY, PLATFORM_GIFT_GOODS_SEAT -> PurseEnum.Type.GOODS_SEAT;
            case SUPPLIER_PROMISE -> PurseEnum.Type.PROMISE;
            case CHANNEL_RECHARGE -> PurseEnum.Type.CHANNEL_PURCHASE;
            default -> null;
        };
    }

    /**
     * 判断同业务单号同类型的变动记录是否已存在
     *
     * <p>资金安全第二道防线: 业务侧的条件更新之外, 再按 {@code bizNo + alterType} 查重。
     * 未带业务单号时无法查重, 返回 false 交由上游条件更新兜底</p>
     *
     * @param rpcReq 动账入参
     * @return 已存在返回 true
     */
    private boolean existsAlterRecord(PurseAlterRpcReq rpcReq) {
        if (rpcReq.getBizNo() == null || rpcReq.getBizNo().isBlank()) {
            return false;
        }
        PurseEnum.User purseUser = PurseEnum.User.getByRole(rpcReq.getIdentity());
        if (purseUser == null) {
            return false;
        }
        return existsAlterRecordByBizNo(rpcReq.getAccountId(), purseUser,
                rpcReq.getPurseType(), rpcReq.getAlterType(), rpcReq.getBizNo());
    }

    /**
     * 按业务单号查询变动记录是否已存在
     *
     * @param accountId 账户ID
     * @param accountType 账户类型
     * @param purseType 钱包科目
     * @param alterType 动账类型
     * @param bizNo 业务单号
     * @return 已存在返回 true
     */
    private boolean existsAlterRecordByBizNo(Long accountId, PurseEnum.User accountType,
                                              PurseEnum.Type purseType, PurseEnum.AlterType alterType,
                                              String bizNo) {
        return bizNo != null && !bizNo.isBlank()
                && findAlterRecordByBizNo(accountId, accountType, purseType, alterType, bizNo, null) != null;
    }

    private AccountPurseAlterRecordVO findAlterRecordByBizNo(Long accountId, PurseEnum.User accountType,
                                                             PurseEnum.Type purseType, PurseEnum.AlterType alterType,
                                                             String bizNo, EarningsEnum.PurseAlterTypeEnum direction) {
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setAccountId(accountId);
        // accountType 必须显式带上: 为空时 DAO 不拼该条件, 查重会跨客户类型误判/漏判
        query.setAccountType(accountType);
        query.setPurseType(purseType);
        query.setAlterType(alterType);
        query.setEarningAlterType(direction);
        query.setJoinRecordKey(bizNo);
        query.resetQuerySingle();
        List<AccountPurseAlterRecordVO> records = accountPurseDomain.queryAccountPurseAlterRecords(query).getRecords();
        return records.isEmpty() ? null : records.getFirst();
    }

    /**
     * 通用动账入参 → 落库变动记录请求
     *
     * <p>身份经 {@code PurseEnum.User} 转为客户类型; 作用域三要素(账户/客户类型/科目)缺一不可,
     * 否则仓储会拼出无 WHERE 的 UPDATE, 故在此前置拦截</p>
     *
     * @param rpcReq 通用动账入参
     * @return 变动记录请求
     */
    private AccountPurseAlterRecordReq toAlterRecordReq(PurseAlterRpcReq rpcReq) {
        ThrowsException.isTrue(rpcReq == null || rpcReq.getAccountId() == null || rpcReq.getIdentity() == null
                || rpcReq.getPurseType() == null || Money.isNull(rpcReq.getAmount())
                || rpcReq.getAlterType() == null, BaseErrorCode.PARAM, "钱包动账参数不完整");
        PurseEnum.User purseUser = PurseEnum.User.getByRole(rpcReq.getIdentity());
        ThrowsException.isTrue(purseUser == null, BaseErrorCode.PARAM, "不支持的账户身份: " + rpcReq.getIdentity());
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(rpcReq.getAccountId());
        req.setAccountType(purseUser);
        req.setPurseType(rpcReq.getPurseType());
        req.setAmount(rpcReq.getAmount());
        req.setAlterType(rpcReq.getAlterType());
        req.setJoinRecordKey(rpcReq.getBizNo());
        req.setRemark(rpcReq.getRemark());
        return req;
    }

    /**
     * 保障会员钱包科目存在
     *
     * <p>存量会员可能无目标科目行, 首次入账前按账号+身份查行并补建; 入账方法带分布式锁,
     * 同账号同科目的补建串行化, 不会产生重复科目行</p>
     *
     * @param rpcReq 动账入参
     */
    private void ensureMemberPurse(PurseAlterRpcReq rpcReq) {
        PurseEnum.User purseUser = PurseEnum.User.getByRole(rpcReq.getIdentity());
        ThrowsException.isTrue(purseUser == null, BaseErrorCode.PARAM,
                "不支持的账户身份: " + rpcReq.getIdentity());
        PurseEnum.Type purseType = rpcReq.getPurseType();
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(rpcReq.getAccountId());
        query.setAccountType(purseUser);
        query.setPurseType(purseType);
        query.resetQuerySingle();
        if (CollUtil.isNotEmpty(accountPurseDomain.queryAccountPurse(query))) {
            return;
        }
        AddAccountPurseReq addReq = new AddAccountPurseReq();
        addReq.setAccountId(rpcReq.getAccountId());
        addReq.setAccountType(purseUser);
        addReq.setPurseType(purseType);
        addReq.setInitAmount(Money.ZERO);
        accountPurseDomain.addAccountPurse(List.of(addReq));
    }

    @Override
    public PurseAggregateRpcVO queryPurseAggregate(PurseAggregateRpcQuery query) {
        ThrowsException.isTrue(query == null || query.getPurseType() == null,
                BaseErrorCode.PARAM, "钱包科目不能为空");
        PurseAggregateDTO aggregate = accountPurseDomain.queryPurseAggregate(query.getPurseType());
        PurseAggregateRpcVO vo = new PurseAggregateRpcVO();
        vo.setPurseType(query.getPurseType());
        vo.setAmount(aggregate == null || aggregate.getAmount() == null ? Money.ZERO : aggregate.getAmount());
        vo.setTotalAmount(aggregate == null || aggregate.getTotalAmount() == null
                ? Money.ZERO : aggregate.getTotalAmount());
        if (aggregate != null) {
            vo.setPendingEntryAmount(aggregate.getPendingEntryAmount());
        }
        if (query.getPurseType() == PurseEnum.Type.GOODS_SEAT) {
            ChannelConfigVO channelConfig = accountPurseConfigDomain.defaultChannelConfig();
            if (channelConfig != null) {
                vo.setSeatPrice(channelConfig.getSeatOriginalPrice());
            }
        }
        return vo;
    }

    @Override
    public Page<AccountAlterRecordRpcVO> queryAccountAlterRecordPage(AccountAlterRecordRpcQuery query) {
        ThrowsException.isTrue(query == null || (query.getPurseType() != PurseEnum.Type.PURCHASE
                        && query.getPurseType() != PurseEnum.Type.GOODS_SEAT),
                BaseErrorCode.PARAM, "MMT 动账记录仅支持采购金与商品席位科目");
        AccountPurseAlterRecordQuery req = new AccountPurseAlterRecordQuery();
        req.setPurseType(query.getPurseType());
        req.setJoinRecordKey(query.getJoinRecordKey());
        req.setAlterTypeList(query.getAlterTypeList());
        req.setEarningAlterType(query.getEarningAlterType());
        if (query.getCreateStartTime() != null || query.getCreateEndTime() != null) {
            req.setCreateTime(new String[]{
                    query.getCreateStartTime() == null ? null
                            : query.getCreateStartTime().format(DATE_TIME_FORMATTER),
                    query.getCreateEndTime() == null ? null
                            : query.getCreateEndTime().format(DATE_TIME_FORMATTER)
            });
        }
        applyPage(req, query.getPageNo(), query.getPageSize());
        Page<AccountPurseAlterRecordVO> page = accountPurseDomain.queryAccountPurseAlterRecordsWithAccountName(req);
        return mapPage(page, this::toAlterRecordRpcVO);
    }

    @Override
    public Page<PurseUserRpcVO> queryPurseUserPage(PurseUserRpcQuery query) {
        ThrowsException.isTrue(query == null || (query.getPurseType() != PurseEnum.Type.BALANCE
                        && query.getPurseType() != PurseEnum.Type.CCI_COIN),
                BaseErrorCode.PARAM, "平台钱包用户列表仅支持余额与CCI币科目");
        PurseUserPageQuery req = new PurseUserPageQuery();
        req.setPurseType(query.getPurseType());
        req.setNickname(query.getNickname());
        if (query.getAccountId() != null) {
            req.setAccountId(query.getAccountId());
        }
        applyPage(req, query.getPageNo(), query.getPageSize());
        Page<PurseUserVO> page = accountPurseDomain.queryPurseUserPage(req);
        return mapPage(page, this::toPurseUserRpcVO);
    }

    private AccountAlterRecordRpcVO toAlterRecordRpcVO(AccountPurseAlterRecordVO source) {
        AccountAlterRecordRpcVO target = new AccountAlterRecordRpcVO();
        target.setAccountId(source.getAccountId());
        target.setAccountName(source.getAccountName());
        target.setAccountHead(source.getAccountHead());
        target.setAccountType(source.getAccountType());
        target.setPurseType(source.getPurseType());
        target.setAlterType(source.getAlterType());
        target.setEarningAlterType(source.getEarningAlterType());
        target.setAmount(source.getAmount());
        target.setSeatNum(source.getSeatNum());
        target.setComputingNum(source.getComputingNum());
        target.setTimesNum(source.getTimesNum());
        target.setJoinRecordId(source.getJoinRecordId());
        target.setJoinRecordKey(source.getJoinRecordKey());
        target.setRemark(source.getRemark());
        target.setCreateTime(source.getCreateTime());
        return target;
    }

    private PurseUserRpcVO toPurseUserRpcVO(PurseUserVO source) {
        PurseUserRpcVO target = new PurseUserRpcVO();
        target.setAccountId(source.getAccountId());
        target.setNickname(source.getNickname());
        target.setHead(source.getHead());
        target.setSettledAmount(source.getSettledAmount());
        target.setBalanceAmount(source.getBalanceAmount());
        return target;
    }

    private void applyPage(BizPageQuery query, Integer pageNo, Integer pageSize) {
        query.reset();
        if (pageNo != null && pageNo > 0) {
            query.setPageNo(pageNo);
        }
        if (pageSize != null && pageSize > 0) {
            query.setPageSize(pageSize);
        }
    }

    private <S, T> Page<T> mapPage(Page<S> source, Function<S, T> mapper) {
        Page<T> target = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        target.setRecords(source.getRecords().stream().map(mapper).toList());
        return target;
    }

}
