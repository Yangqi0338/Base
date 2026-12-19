package com.newzkl.platform.base.biz.store.application.service.provider;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.facade.StoreAccountFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountPaySaveReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountRelationRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountSaveReq;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountCreateReq;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountPayMsg;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 门店用户关系facade
 */
@Component
@Setter(onMethod_ = @Autowired)
@Slf4j
public class StoreAccountFacadeImpl implements StoreAccountFacade {
    @Autowired
    private StoreAccountDomain storeAccountDomain;

    /**
     * 创建门店用户关系
     *
     * @param req 请求参数
     */
    @Override
    public void createStoreAccount(StoreAccountSaveReq req) {
        storeAccountDomain.createStoreAccount(TransferUtils.transfer(req, StoreAccountCreateReq::new));
    }

    @Override
    public void bindOnRegistration(StoreAccountSaveReq req) {
        storeAccountDomain.bindOnRegistration(TransferUtils.transfer(req, StoreAccountCreateReq::new));
    }

    /**
     * 门店客户支付事件
     *
     * @param req 支付事件入参
     */
    @Override
    public void storeAccountPayEvent(StoreAccountPaySaveReq req) {
        StoreAccountPayMsg msg = new StoreAccountPayMsg();
        msg.setStoreId(req.getStoreId());
        msg.setAccountId(req.getAccountId());
        msg.setPayAmount(req.getPayAmount());
        storeAccountDomain.storeAccountPayEvent(msg);
    }

    @Override
    public List<StoreAccountRelationRpcVO> batchQueryByAccountIds(StoreAccountBatchRpcQuery query) {
        Map<Long, StoreAccountRes> storeMap = storeAccountDomain.batchQueryStoreByAccountIds(query.getAccountIdList());
        if (CollUtil.isEmpty(storeMap)) {
            return List.of();
        }
        return TransferUtils.transfers(storeMap.values(), StoreAccountRelationRpcVO::new);
    }
}
