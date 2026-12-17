package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Service;

/**
 * 钱包出站端口实现 (调用 biz-finance 域)
 *
 * @author noah
 */
@Service("marketPurseApi")
public class PurseApiImpl implements PurseApi {

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public void purseAdd(String bizNo, Long accountId, PurseEnum.Type purseType, PurseEnum.AlterType alterType, Money amount) {
        PurseAlterRpcReq req = new PurseAlterRpcReq();
        req.setBizNo(bizNo);
        // 分佣受益人只会是 C 端会员
        req.setAccountId(accountId);
        req.setIdentity(AccountEnum.Identity.MEMBER);
        req.setPurseType(purseType);
        req.setAlterType(alterType);
        req.setAmount(Money.isNull(amount) ? Money.ZERO : amount);
        req.setRemark("CCI分佣奖励入账: " + bizNo);
        purseFacade.purseAdd(req);
    }
}
