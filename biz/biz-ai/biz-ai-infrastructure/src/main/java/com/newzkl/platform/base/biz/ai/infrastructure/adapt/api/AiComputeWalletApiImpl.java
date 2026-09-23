package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiComputeWalletApi;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeDeductCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeGiftCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeRefundCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeWallet;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 算力钱包端口实现（跨域调用 biz-finance 算力动账契约，唯一触碰财务域 facade 的位置）
 *
 * <p>整数算力与财务金额的换算收敛在此: AI 域只见整数算力</p>
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class AiComputeWalletApiImpl implements AiComputeWalletApi {

    private final PurseFacade purseFacade;

    @Override
    public AiComputeWallet queryWallet(Long accountId) {
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountId(accountId);
        query.setIdentity(AccountEnum.Identity.SUPPLIER);
        query.setPurseType(PurseEnum.Type.AI_TOKEN);
        List<PurseBalanceRpcVO> purseList = purseFacade.queryAccountPurse(query);
        if (CollUtil.isEmpty(purseList)) {
            return new AiComputeWallet(accountId, 0, 0);
        }
        PurseBalanceRpcVO purse = purseList.get(0);
        return new AiComputeWallet(accountId,
                toCompute(purse.getAmount()), toCompute(purse.getTotalAmount()));
    }

    @Override
    public void deduct(AiComputeDeductCmd cmd) {
        purseFacade.purseSubAmount(toRpcReq(PurseEnum.AlterType.AI_COMPUTE_DEDUCT,
                cmd.accountId(), cmd.bizNo(), cmd.compute(), cmd.remark()));
    }

    @Override
    public void refund(AiComputeRefundCmd cmd) {
        purseFacade.purseRefundAddAmount(toRpcReq(PurseEnum.AlterType.AI_COMPUTE_REFUND,
                cmd.accountId(), cmd.bizNo(), cmd.compute(), cmd.remark()));
    }

    @Override
    public void gift(AiComputeGiftCmd cmd) {
        purseFacade.purseAddAmount(toRpcReq(PurseEnum.AlterType.AI_COMPUTE_GIFT,
                cmd.accountId(), cmd.bizNo(), cmd.compute(), cmd.remark()));
    }

    /**
     * 算力命令 → 财务域通用钱包动账请求
     *
     * <p>算力钱包作用域与动账类型在此钉死: 客户类型固定供应商, 科目固定算力账户</p>
     */
    private PurseAlterRpcReq toRpcReq(PurseEnum.AlterType alterType, Long accountId, String bizNo,
                                      Integer compute, String remark) {
        PurseAlterRpcReq req = new PurseAlterRpcReq();
        req.setAccountId(accountId);
        req.setAccountType(PurseEnum.User.SUPPLIER);
        req.setPurseType(PurseEnum.Type.AI_TOKEN);
        req.setAmount(toMoney(compute));
        req.setAlterType(alterType);
        req.setBizNo(bizNo);
        req.setRemark(remark);
        return req;
    }

    /**
     * 整数算力 → 财务金额
     * @ext 1 算力 = 1.00 元; 算力为空按 0 元
     */
    private Money toMoney(Integer compute) {
        long cent = compute == null ? 0L : compute * 100L;
        return Money.of(cent);
    }

    /**
     * 财务金额 → 整数算力
     * @ext 1 算力 = 1.00 元; 金额为空按 0 算力
     */
    private int toCompute(Money money) {
        if (money == null || money.isNull()) {
            return 0;
        }
        return (int) (money.getCent() / 100);
    }
}
