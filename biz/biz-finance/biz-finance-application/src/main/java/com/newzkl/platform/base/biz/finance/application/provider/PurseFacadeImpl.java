package com.newzkl.platform.base.biz.finance.application.provider;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.TripartitePurseDomain;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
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
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.biz.finance.facade.model.InitFinanceReq;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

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
            addAccountPurseReqs.add(buildAddAccountPurseReq(req, PurseEnum.Type.AI_TOKEN));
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
    public void promiseRecharge(Long supplierId, Money amount) {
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
    public void channelBalanceSync(Long accountId, Money amount) {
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
     * @param supplierId 供应商账号ID
     * @param amount     退回金额
     */
    @Override
    public void refundOverDeposit(Long supplierId, Money amount) {
        throw new PlatformException(BaseErrorCode.CUSTOM, "保证金退回功能尚未实现");
    }

    @Override
    public AccountTripartitePurseRpcVO queryAccountTripartitePurse(Long accountId) {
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

    /**
     * 钱包科目出账扣减
     *
     * <p>余额条件原子扣减 + 动账一体落库; 幂等键同类型动账已存在时直接拒绝</p>
     */
    @Override
    public void purseSubAmount(PurseAlterRpcReq req) {
        ensurePurse(req);
        // TODO P1 动账记录 joinRecordKey 升级为唯一索引, 以 DB 约束兜底并发重复提交
        if (existsAlterRecord(req)) {
            throw new PlatformException(BaseErrorCode.CUSTOM, "重复的钱包扣减请求: " + req.getBizNo());
        }
        accountPurseDomain.subAmount(buildPurseAlterRecordReq(req));
    }

    /**
     * 钱包科目入账
     *
     * <p>增额计累计 + 动账一体落库; 幂等键同类型动账已存在时直接拒绝</p>
     */
    @Override
    public void purseAddAmount(PurseAlterRpcReq req) {
        ensurePurse(req);
        if (existsAlterRecord(req)) {
            throw new PlatformException(BaseErrorCode.CUSTOM, "重复的钱包入账请求: " + req.getBizNo());
        }
        accountPurseDomain.addAmount(buildPurseAlterRecordReq(req));
    }

    /**
     * 钱包科目返还入账
     *
     * <p>增额不计累计(返还原账口径); 幂等键同类型动账已存在时幂等跳过, 不重复入账</p>
     */
    @Override
    public void purseRefundAddAmount(PurseAlterRpcReq req) {
        ensurePurse(req);
        if (existsAlterRecord(req)) {
            return;
        }
        accountPurseDomain.refundAddAmount(buildPurseAlterRecordReq(req));
    }

    /**
     * 确保动账科目存在
     *
     * <p>存量账户开户早于科目上线的场景, 动账前懒建零余额科目(先查后建, 与 initFinance 同模式),
     * 否则条件更新命中 0 行导致动账失败</p>
     */
    private void ensurePurse(PurseAlterRpcReq req) {
        if (req.getAccountId() == null || req.getAccountType() == null || req.getPurseType() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "钱包动账作用域不完整");
        }
        AccountPurseQuery query = new AccountPurseQuery();
        query.setAccountId(req.getAccountId());
        query.setAccountType(req.getAccountType());
        query.setPurseType(req.getPurseType());
        List<AccountPurseVO> purseList = accountPurseDomain.queryAccountPurse(query);
        if (CollUtil.isNotEmpty(purseList)) {
            return;
        }
        AddAccountPurseReq addReq = new AddAccountPurseReq();
        addReq.setAccountId(req.getAccountId());
        addReq.setAccountType(req.getAccountType());
        addReq.setPurseType(req.getPurseType());
        accountPurseDomain.addAccountPurse(List.of(addReq));
    }

    /**
     * 按幂等键查同类型动账记录是否存在
     */
    private boolean existsAlterRecord(PurseAlterRpcReq req) {
        if (StrUtil.isBlank(req.getBizNo())) {
            throw new PlatformException(BaseErrorCode.PARAM, "业务幂等键不能为空");
        }
        AccountPurseAlterRecordQuery query = new AccountPurseAlterRecordQuery();
        query.setAccountId(req.getAccountId());
        query.setAccountType(req.getAccountType());
        query.setPurseType(req.getPurseType());
        query.setAlterType(req.getAlterType());
        query.setJoinRecordKey(req.getBizNo());
        return CollUtil.isNotEmpty(accountPurseDomain.queryAccountPurseAlterRecords(query).getRecords());
    }

    /**
     * 通用钱包动账请求 → 动账明细入参
     */
    private AccountPurseAlterRecordReq buildPurseAlterRecordReq(PurseAlterRpcReq rpcReq) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(rpcReq.getAccountId());
        req.setAccountType(rpcReq.getAccountType());
        req.setPurseType(rpcReq.getPurseType());
        req.setAmount(rpcReq.getAmount());
        req.setAlterType(rpcReq.getAlterType());
        req.setJoinRecordKey(rpcReq.getBizNo());
        req.setRemark(rpcReq.getRemark());
        return req;
    }
}
