package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Component;

/**
 * AI 做图钱包端口实现
 *
 * <p>供应商 AI 消耗统一走营销金科目, 科目与动账类型的口径只在此收敛;
 * 跨域仅触碰财务域 {@code PurseFacade}</p>
 *
 * @author Reach
 */
@Component
public class AiWalletApiImpl implements AiWalletApi {

    /**
     * AI 消耗的营销金科目
     */
    private static final PurseEnum.Type PURSE_TYPE = PurseEnum.Type.MARKETING;

    /**
     * AI 能力仅面向供应商
     */
    private static final AccountEnum.Identity IDENTITY = AccountEnum.Identity.SUPPLIER;

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public Money marketingBalance(Long accountId) {
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountId(accountId);
        query.setIdentity(IDENTITY);
        query.setPurseType(PURSE_TYPE);
        return purseFacade.queryAccountPurse(query).stream()
                .filter(purse -> PURSE_TYPE == purse.getPurseType())
                .map(PurseBalanceRpcVO::getAmount)
                .filter(amount -> !Money.isNull(amount))
                .findFirst()
                .orElse(Money.ZERO);
    }

    @Override
    public void deduct(Long accountId, Money amount, String bizNo, String remark) {
        try {
            purseFacade.purseDeduct(buildReq(accountId, amount, bizNo, remark, PurseEnum.AlterType.AI_TASK_DEDUCT));
        } catch (PlatformException | BusinessException e) {
            // 财务域条件更新命中 0 行 = 科目缺失或余额不足, 统一翻译为可读提示
            ThrowsException.exception(BaseErrorCode.PARAM.getCode(), "营销金余额不足，请先充值");
        }
    }

    @Override
    public void refund(Long accountId, Money amount, String bizNo, String remark) {
        purseFacade.purseRefund(buildReq(accountId, amount, bizNo, remark, PurseEnum.AlterType.AI_TASK_REFUND));
    }

    /**
     * 组装财务域动账入参
     *
     * @param accountId 账号 ID
     * @param amount    金额
     * @param bizNo     业务单号
     * @param remark    备注
     * @param alterType 动账语义类型
     * @return 动账入参
     */
    private static PurseAlterRpcReq buildReq(Long accountId, Money amount, String bizNo, String remark,
                                             PurseEnum.AlterType alterType) {
        PurseAlterRpcReq req = new PurseAlterRpcReq();
        req.setAccountId(accountId);
        req.setIdentity(IDENTITY);
        req.setPurseType(PURSE_TYPE);
        req.setAmount(amount);
        req.setAlterType(alterType);
        req.setBizNo(bizNo);
        req.setRemark(remark);
        return req;
    }
}
