package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciChannelGoodsDTO;
import com.newzkl.platform.base.biz.market.model.query.cci.CciChannelGoodsQuery;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.CancelSelectedRpcReq;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.ChannelSelectedSpuRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsRpcQuery;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/** {@link StoreGoodsApi} 的 RPC 适配器。 */
@Component("marketStoreGoodsApi")
public class StoreGoodsApiImpl implements StoreGoodsApi {

    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    @Override
    public List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> spuIds) {
        return storeGoodsFacade.queryChannelExistGoodsIds(ChannelGoodsRpcQuery.of(channelId, spuIds));
    }

    @Override
    public Long queryGoodsIdById(Long storeGoodsId, Long channelId) {
        return storeGoodsFacade.queryGoodsIdById(StoreGoodsRpcQuery.of(storeGoodsId, channelId));
    }

    @Override
    public void cancelSelected(Long goodsId, Long channelId) {
        storeGoodsFacade.cancelSelected(CancelSelectedRpcReq.of(goodsId, channelId));
    }

    @Override
    public Page<CciChannelGoodsDTO> pageChannelSelectedSpu(CciChannelGoodsQuery query) {
        ChannelSelectedSpuRpcQuery rpcQuery = TransferUtils.transfer(query, ChannelSelectedSpuRpcQuery::new);
        Page<StoreGoodsDetailRpcVO> page = storeGoodsFacade.pageChannelSelectedSpu(rpcQuery);
        return TransferUtils.transferPage(page, CciChannelGoodsDTO.class);
    }

    @Override
    public Page<StoreGoodsDetailRpcVO> pageChannelSpuDetail(CciChannelGoodsQuery query) {
        ChannelSelectedSpuRpcQuery rpcQuery = TransferUtils.transfer(query, ChannelSelectedSpuRpcQuery::new);
        return storeGoodsFacade.pageChannelSelectedSpu(rpcQuery);
    }
}
