package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.facade.VideoFacade;
import com.newzkl.platform.base.biz.content.facade.model.GoodsVideoCreateRpcCommand;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ContentApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * 内容服务出站端口实现
 *
 * @author KC
 */
@Component
public class ContentApiImpl implements ContentApi {

    @RpcReference
    private VideoFacade videoFacade;

    @Override
    public Long createGoodsVideo(Long accountId, Long materialId, Long goodsId, Long spuId, Long supplierId,
                                 Long videoCategoryId) {
        GoodsVideoCreateRpcCommand command = GoodsVideoCreateRpcCommand.builder()
                .accountId(accountId)
                .materialId(materialId)
                .goodsId(goodsId)
                .spuId(spuId)
                .supplierId(supplierId)
                .videoCategoryId(videoCategoryId)
                .build();

        return videoFacade.createGoodsVideo(command);
    }

    @Override
    public void offlineGoodsVideo(Long videoId) {
        videoFacade.offlineGoodsVideo(videoId);
    }
}
