package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * AI 算力钱包端口实现
 *
 * <p>供应商 AI 消耗统一走算力科目, 科目与动账类型的口径只在此收敛;
 * 算力账户复用 {@code account_purse.amount} 装算力整值(1 分槽位 = 1 个算力),
 * 与商品位同口径; 跨域仅触碰财务域 {@code PurseFacade}</p>
 *
 * @author Reach
 */
@Component
public class AiWalletApiImpl implements AiWalletApi {

    /**
     * AI 消耗的算力科目
     */
    private static final PurseEnum.Type PURSE_TYPE = PurseEnum.Type.COMPUTING;

    /**
     * AI 能力仅面向供应商
     */
    private static final AccountEnum.Identity IDENTITY = AccountEnum.Identity.SUPPLIER;

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public Long computingBalance(Long accountId) {
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountId(accountId);
        query.setIdentity(IDENTITY);
        query.setPurseType(PURSE_TYPE);
        // 算力科目的 amount 出参已清空, 余额只能取整型 computingNum
        return purseFacade.queryAccountPurse(query).stream()
                .filter(purse -> PURSE_TYPE == purse.getPurseType())
                .map(PurseBalanceRpcVO::getComputingNum)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(0L);
    }

    @Override
    public void deduct(Long accountId, Long computing, String bizNo, String remark) {
        try {
            purseFacade.purseDeduct(buildReq(accountId, computing, bizNo, remark, PurseEnum.AlterType.AI_TASK_DEDUCT));
        } catch (PlatformException | BusinessException e) {
            // 财务域条件更新命中 0 行 = 科目缺失或算力不足, 统一翻译为可读提示
            ThrowsException.exception(FinanceErrorCode.COMPUTING_BALANCE_NOT_ENOUGH);
        }
    }

    @Override
    public void refund(Long accountId, Long computing, String bizNo, String remark) {
        purseFacade.purseRefund(buildReq(accountId, computing, bizNo, remark, PurseEnum.AlterType.AI_TASK_REFUND));
    }

    /**
     * 组装财务域动账入参
     *
     * @param accountId 账号 ID
     * @param computing 算力值
     * @param bizNo     业务单号
     * @param remark    备注
     * @param alterType 动账语义类型
     * @return 动账入参
     */
    private static PurseAlterRpcReq buildReq(Long accountId, Long computing, String bizNo, String remark,
                                             PurseEnum.AlterType alterType) {
        PurseAlterRpcReq req = new PurseAlterRpcReq();
        req.setAccountId(accountId);
        req.setIdentity(IDENTITY);
        req.setPurseType(PURSE_TYPE);
        req.setAmount(Money.of(computing));
        req.setAlterType(alterType);
        req.setBizNo(bizNo);
        // 动账备注结构固定为「关联单号 + 备注」, 单号取 ai_task.taskNo
        req.setRemark("关联单号:{" + bizNo + "},备注:{" + remark + "}");
        return req;
    }
}
