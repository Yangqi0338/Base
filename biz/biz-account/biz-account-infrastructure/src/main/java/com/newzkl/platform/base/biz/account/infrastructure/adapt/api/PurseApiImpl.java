package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.finance.facade.model.InitFinanceReq;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PurseAmountRes;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code FinancePurseApi} 默认兜底实现
 *
 * <p>TODO[cross-service]: 资金域(finance)为独立服务, 跨域 provider 链已整体延迟。
 * 入口 starter 侧应以远程 Dubbo consumer 覆盖此默认实现。</p>
 *
 * @author KC
 */
@Component("accountPurseApi")
public class PurseApiImpl implements PurseApi {

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public void initFinance(Long accountId, String username, PurseEnum.User user) {
        InitFinanceReq req = new InitFinanceReq();
        req.setAccountId(accountId);
        req.setAccountName(username);
        req.setPurseUser(user);
        purseFacade.initFinance(req);
    }

    @Override
    public PurseAmountRes queryPurse(AccountPurseRpcQuery req) {
        List<PurseBalanceRpcVO> purseBalanceRpcVOS = purseFacade.queryAccountPurse(req);
        return TransferUtils.transfer(CollUtil.getFirst(purseBalanceRpcVOS), PurseAmountRes.class);
    }
}
