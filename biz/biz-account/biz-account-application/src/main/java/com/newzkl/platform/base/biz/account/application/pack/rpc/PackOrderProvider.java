package com.newzkl.platform.base.biz.account.application.pack.rpc;

import com.newzkl.platform.base.biz.account.domain.service.PackOrderDomain;
import com.newzkl.platform.base.biz.account.facade.PackOrderFacade;
import com.newzkl.platform.base.biz.account.facade.model.PackOrderFacadeDTO;
import com.newzkl.platform.base.biz.account.facade.model.PackOrderRpcQuery;
import com.newzkl.platform.base.biz.account.model.pack.res.PackOrderRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 入会礼包订单对外契约实现 (inbound provider)
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class PackOrderProvider implements PackOrderFacade {

    private final PackOrderDomain packOrderDomain;

    @Override
    public PackOrderFacadeDTO packOrderVO(PackOrderRpcQuery query) {
        Long orderId = query.getOrderId();
        PackOrderRes res = packOrderDomain.packOrderVO(orderId);
        return TransferUtils.transfer(res, PackOrderFacadeDTO::new);
    }

    @Override
    public void paySuccess(PackOrderRpcQuery query) {
        Long orderId = query.getOrderId();
        packOrderDomain.paySuccess(orderId);
    }
}
