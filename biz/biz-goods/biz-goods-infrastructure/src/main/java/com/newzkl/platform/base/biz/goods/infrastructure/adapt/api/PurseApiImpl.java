package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.PurseAmountRes;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code PurseApi} 默认兜底实现
 *
 * <p>TODO[cross-service]: 钱包域(finance)跨域链延迟, 入口 starter 侧远程 consumer 覆盖。</p>
 *
 * @author KC
 */
@Slf4j
@Component("goodsPurseApi")
public class PurseApiImpl implements PurseApi {

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public List<PurseAmountRes> queryPurse(AccountPurseRpcQuery req) {
        List<PurseBalanceRpcVO> purseBalanceRpcVOS = purseFacade.queryAccountPurse(req);
        List<PurseAmountRes> result = TransferUtils.transfers(purseBalanceRpcVOS, PurseAmountRes.class);
        int accountCount = req == null || req.getAccountIdList() == null ? 0 : req.getAccountIdList().size();
        if (result == null || result.isEmpty()) {
            log.warn("[goods][purse] 钱包余额查询为空 accountCount={}", accountCount);
        } else {
            log.debug("[goods][purse] 钱包余额查询完成 accountCount={} count={}", accountCount, result.size());
        }
        return result;
    }
}
