package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.biz.goods.facade.GoodsTagFacade;
import com.newzkl.platform.base.biz.goods.facade.model.*;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import org.springframework.stereotype.Component;
import java.util.List;

/**
 * 商品标签跨域适配
 */
@Component("orderGoodsTagApi")
public class GoodsTagApiImpl implements GoodsTagApi {
    @RpcReference
    private GoodsTagFacade facade;

    @Override
    public List<SpuTagsVO> current(List<Long> ids, Identity identity) {
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(ids);
        query.setIdentityCode(identity == null ? null : identity.getCode());
        return facade.current(query);
    }
    @Override
    public List<SpuTagsVO> capture(List<Long> ids) {
        GoodsTagCaptureRpcQuery query = new GoodsTagCaptureRpcQuery();
        query.setSpuIds(ids);
        return facade.capture(query);
    }

    @Override
    public List<SpuTagsVO> historical(List<SpuTagsVO> snapshots, Identity identity) {
        GoodsTagHistoryRpcQuery query = new GoodsTagHistoryRpcQuery();
        query.setSnapshots(snapshots);
        query.setIdentityCode(identity == null ? null : identity.getCode());
        return facade.historical(query);
    }
}
