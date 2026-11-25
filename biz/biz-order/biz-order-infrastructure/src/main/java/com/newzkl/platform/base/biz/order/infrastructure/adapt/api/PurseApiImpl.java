package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBizNoRpcQuery;
import com.newzkl.platform.base.biz.order.model.dto.MemberComboBalanceDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.HuiFuPurseInfo;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service("orderPurseApi")
public class PurseApiImpl implements PurseApi {

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public HuiFuPurseInfo queryHuiFuPurse(Long accountId) {
        AccountTripartitePurseRpcVO tripartitePurseVO = purseFacade.queryAccountTripartitePurse(AccountTripartitePurseRpcQuery.of(accountId));
        String huifuId = tripartitePurseVO.getHuifuId();

        HuiFuPurseInfo huiFuPurseInfo = new HuiFuPurseInfo();
        huiFuPurseInfo.setAccountId(accountId);

        // 如果 汇付id为空, 且当前环境是开发环境, 则使用汇付测试id, 保证简易测试流程通畅
        if (StrUtil.isBlank(huifuId) && SecurityContextHolder.isDev()) {
            huifuId = FinanceProperties.HuiFuProperties.sysId;
        }
        huiFuPurseInfo.setHuifuId(huifuId);
        return huiFuPurseInfo;
    }

    @Override
    public MemberComboBalanceDTO queryComboBalance(Long accountId) {
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountId(accountId);
        query.setIdentity(AccountEnum.Identity.MEMBER);
        query.setPurseTypeList(List.of(PurseEnum.Type.BALANCE, PurseEnum.Type.CCI));
        MemberComboBalanceDTO comboBalance = new MemberComboBalanceDTO();
        comboBalance.setBalance(Money.ZERO);
        comboBalance.setCci(Money.ZERO);
        for (PurseBalanceRpcVO purse : purseFacade.queryAccountPurse(query)) {
            if (purse.getPurseType() == PurseEnum.Type.BALANCE && !Money.isNull(purse.getAmount())) {
                comboBalance.setBalance(purse.getAmount());
            } else if (purse.getPurseType() == PurseEnum.Type.CCI && !Money.isNull(purse.getAmount())) {
                comboBalance.setCci(purse.getAmount());
            }
        }
        return comboBalance;
    }

    @Override
    public void deductComboPay(String orderNo, Long accountId, Money cciAmount, Money balanceAmount) {
        Money cci = Money.isNull(cciAmount) ? Money.ZERO : cciAmount;
        Money balance = Money.isNull(balanceAmount) ? Money.ZERO : balanceAmount;
        Money balanceDeducted = Money.ZERO;
        try {
            if (balance.greaterThan(Money.ZERO)) {
                purseFacade.purseDeduct(buildDeductReq(orderNo, accountId, PurseEnum.Type.BALANCE,
                        PurseEnum.AlterType.BALANCE_PAY_DEDUCT, balance));
                balanceDeducted = balance;
            }
            if (cci.greaterThan(Money.ZERO)) {
                purseFacade.purseDeduct(buildDeductReq(orderNo, accountId, PurseEnum.Type.CCI,
                        PurseEnum.AlterType.CCI_ORDER_PAY_DEDUCT, cci));
            }
        } catch (BusinessException e) {
            // 原子补偿: 任一科目扣款失败(余额不足等)先返还已扣部分再整单失败, 不拉三方支付
            log.warn("组合支付扣款失败, 返还已扣部分: orderNo={}, balanceDeducted={}", orderNo, balanceDeducted.getCent(), e);
            refundDeducted(orderNo, accountId, balanceDeducted);
            throw e;
        }
    }

    @Override
    public void refundComboPay(String orderNo) {
        purseFacade.purseRefundByBizNo(PurseBizNoRpcQuery.of(orderNo));
    }

    /**
     * 返还已扣的余额部分 (扣款失败补偿)
     *
     * <p>只处理余额科目: 扣款顺序为先余额后 CCI, 失败时最多只有余额已扣;
     * 返还幂等由 purseRefund 按业务单号+类型查重兜底</p>
     *
     * @param orderNo        交易单号 (扣款流水业务单号)
     * @param accountId      会员账号ID
     * @param balanceDeducted 已扣余额金额, 0 跳过
     */
    private void refundDeducted(String orderNo, Long accountId, Money balanceDeducted) {
        if (!balanceDeducted.greaterThan(Money.ZERO)) {
            return;
        }
        try {
            purseFacade.purseRefund(buildDeductReq(orderNo, accountId, PurseEnum.Type.BALANCE,
                    PurseEnum.AlterType.BALANCE_PAY_REFUND, balanceDeducted));
        } catch (Exception ex) {
            // 返还失败不吞扣款异常: 残留扣款由取消/超时关单返还链路兜底
            log.error("组合支付扣款失败补偿返还异常, 留待取消/关单返还: orderNo={}", orderNo, ex);
        }
    }

    /**
     * 构建组合支付扣款动账请求
     *
     * @param orderNo   交易单号 (业务单号, 供幂等查重)
     * @param accountId 会员账号ID
     * @param purseType 钱包科目
     * @param alterType 出账/返还语义类型
     * @param amount    动账金额
     * @return 动账请求
     */
    private PurseAlterRpcReq buildDeductReq(String orderNo, Long accountId, PurseEnum.Type purseType,
                                            PurseEnum.AlterType alterType, Money amount) {
        PurseAlterRpcReq req = new PurseAlterRpcReq();
        req.setAccountId(accountId);
        req.setIdentity(AccountEnum.Identity.MEMBER);
        req.setPurseType(purseType);
        req.setAmount(amount);
        req.setAlterType(alterType);
        req.setBizNo(orderNo);
        req.setRemark("组合支付: " + orderNo);
        return req;
    }
}
