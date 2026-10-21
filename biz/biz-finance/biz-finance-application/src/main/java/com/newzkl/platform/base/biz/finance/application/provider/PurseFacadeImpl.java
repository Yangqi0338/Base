package com.newzkl.platform.base.biz.finance.application.provider;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelBalanceSyncRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.InitFinanceReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.SupplierPromiseRpcReq;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.pay.vo.CommitInfoExt;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.AddAccountPurseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.AmountDistributionReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountTripartitePurseVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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

    @Override
    public void initFinance(InitFinanceReq req) {
        // 供应商3个账户 0：货款账户 3、保证金账户 4、营销账户  5、商品位
        List<AddAccountPurseReq> addAccountPurseReqs = new ArrayList<>();

        addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.TOTAL));

        if (req.getPurseUser() == PurseEnum.User.SUPPLIER) {
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.PROMISE));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.SUPPLIER_INCOME));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.MARKETING));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.GOODS_SEAT));
        }

        if (req.getPurseUser() == PurseEnum.User.CHANNEL || req.getPurseUser() == PurseEnum.User.MMT_CHANNEL) {
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.PURCHASE));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.GOODS_SEAT));
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.GOODS_INCOME));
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
    public void promiseRecharge(SupplierPromiseRpcReq rpcReq) {
        Long supplierId = rpcReq.getSupplierId();
        Money amount = rpcReq.getAmount();
        // 等价 new-scm BalancePayApiImpl.promiseRecharge: 增保证金账户余额 + 落保证金充值动账记录, addAmount 一体完成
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
        // 对齐 new-scm AccountPurseApiImpl.channelSyncByDownStream: 身份必填, 金额空或零视为无需同步直接返回
        if (accountId == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "错误的身份信息");
        }
        if (amount == null || amount.isNull() || amount.isZero()) {
            return;
        }
        AmountDistributionReq req = new AmountDistributionReq();
        req.setAccountId(accountId);
        req.setAmount(amount);
        PlatformResult<Object> result = purseService.channelBalanceSync(req);
        if (!result.isSuccess()) {
            throw new PlatformException(BaseErrorCode.CUSTOM, result.getMessage());
        }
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
        AccountTripartitePurseVO detail = tripartitePurseDomain.detail(accountId);
        AccountTripartitePurseRpcVO rpcVO = new AccountTripartitePurseRpcVO();
        if (detail != null) {
            TransferUtils.transfer(detail, rpcVO);
            String commitInfo = detail.getCommitInfo();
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
    public void purseDeduct(PurseAlterRpcReq rpcReq) {
        // 幂等: 同业务单号同类型的出账只允许一次, 兜住重放与重复提交
        if (existsAlterRecord(rpcReq)) {
            throw new PlatformException(BaseErrorCode.REPEAT, "重复的动账请求: " + rpcReq.getBizNo());
        }
        accountPurseDomain.subAmount(toAlterRecordReq(rpcReq));
    }

    @Override
    public void purseRefund(PurseAlterRpcReq rpcReq) {
        // 幂等: 同业务单号同类型的返还只入账一次, 兜住重放/人工补单/事务重试, 防重复加钱
        if (rpcReq.getBizNo() != null && !rpcReq.getBizNo().isBlank() && existsAlterRecord(rpcReq)) {
            log.warn("钱包返还重复请求已跳过 bizNo={} alterType={}", rpcReq.getBizNo(), rpcReq.getAlterType());
            return;
        }
        // 返还走 refundAddAmount: 加回余额但不计入累计额度, 与出账成对无痕
        accountPurseDomain.refundAddAmount(toAlterRecordReq(rpcReq));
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
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setAccountId(rpcReq.getAccountId());
        // accountType 必须显式带上: 为空时 DAO 不拼该条件, 查重会跨客户类型误判/漏判
        query.setAccountType(purseUser);
        query.setPurseType(rpcReq.getPurseType());
        query.setAlterType(rpcReq.getAlterType());
        query.setJoinRecordKey(rpcReq.getBizNo());
        query.resetQuerySingle();
        return CollUtil.isNotEmpty(accountPurseDomain.queryAccountPurseAlterRecords(query).getRecords());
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
        if (rpcReq == null || rpcReq.getAccountId() == null || rpcReq.getIdentity() == null
                || rpcReq.getPurseType() == null || Money.isNull(rpcReq.getAmount())
                || rpcReq.getAlterType() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "钱包动账参数不完整");
        }
        PurseEnum.User purseUser = PurseEnum.User.getByRole(rpcReq.getIdentity());
        if (purseUser == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "不支持的账户身份: " + rpcReq.getIdentity());
        }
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
}
