package com.newzkl.platform.base.biz.market.facade;


import com.newzkl.platform.base.biz.market.facade.model.UpDownReq;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;

import java.util.List;

public interface StoreGoodsFacade {
    void upDownEvent(UpDownReq event);

	List<Long> getDistributedGoodsIdList(Long channelId);

    List<StoreGoodsDetailRpcVO> listByIdList(List<Long> idList);
}
