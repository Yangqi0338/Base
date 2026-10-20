package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.facade.MaterialRelationFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuIdsRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoSyncRpcReq;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * SPU 短视频关联端口实现
 *
 * <p>跨域只在此触碰 content 域 {@code MaterialRelationFacade}, 绑定规则与存储均在内容域</p>
 *
 * @author KC
 */
@Component
public class MaterialVideoApiImpl implements MaterialVideoApi {

    @RpcReference
    private MaterialRelationFacade materialRelationFacade;

    @Override
    public void syncSpuVideos(Long accountId, Long spuId, List<Long> materialIds) {
        if (materialIds == null) {
            return;
        }
        MaterialSpuVideoSyncRpcReq req = new MaterialSpuVideoSyncRpcReq();
        req.setAccountId(accountId);
        req.setSpuId(spuId);
        req.setMaterialIds(materialIds);
        materialRelationFacade.syncSpuVideos(req);
    }

    @Override
    public List<MaterialVideoDTO> listSpuVideos(Long spuId) {
        if (spuId == null) {
            return List.of();
        }
        MaterialSpuVideoRpcQuery query = new MaterialSpuVideoRpcQuery();
        query.setSpuId(spuId);
        return TransferUtils.transfers(materialRelationFacade.listSpuVideos(query), MaterialVideoDTO::new);
    }

    @Override
    public List<Long> spuIdsWithVideos(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        MaterialSpuIdsRpcQuery query = new MaterialSpuIdsRpcQuery();
        query.setSpuIdList(spuIds);
        return materialRelationFacade.spuIdsWithVideos(query);
    }
}
