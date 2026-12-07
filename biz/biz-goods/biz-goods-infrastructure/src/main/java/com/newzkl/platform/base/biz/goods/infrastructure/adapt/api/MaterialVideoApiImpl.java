package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.facade.MaterialFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialAuditReq;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuIdsRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuImageBindRpcCommand;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuImageRelationsRpcCommand;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoBindRpcCommand;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoCountRpcVO;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRelationsRpcCommand;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRpcQuery;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import com.newzkl.platform.base.common.ddd.model.vo.MaterialInfo;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SPU 短视频关联端口实现
 *
 * <p>跨域只在此触碰 content 域 {@code MaterialFacade}, 绑定规则与存储均在内容域</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class MaterialVideoApiImpl implements MaterialVideoApi {

    @RpcReference
    private MaterialFacade materialFacade;

    @Override
    public MaterialVideoDTO prepareSpuVideo(Long accountId, MaterialInfo material) {
        MaterialSpuVideoBindRpcCommand command = new MaterialSpuVideoBindRpcCommand();
        command.setAccountId(accountId);
        command.setMaterialId(material.getId());
        command.setUrl(material.getUrl());
        return TransferUtils.transfer(materialFacade.prepareSpuVideo(command), MaterialVideoDTO.class);
    }

    @Override
    public void appendSpuVideoRelations(Long accountId, Long spuId, List<Long> materialIds) {
        MaterialSpuVideoRelationsRpcCommand command = new MaterialSpuVideoRelationsRpcCommand();
        command.setAccountId(accountId);
        command.setSpuId(spuId);
        command.setMaterialIds(materialIds);
        materialFacade.appendSpuVideoRelations(command);
    }

    @Override
    public List<MaterialVideoDTO> listSpuVideos(Long spuId) {
        if (spuId == null) {
            return List.of();
        }
        MaterialSpuVideoRpcQuery query = new MaterialSpuVideoRpcQuery();
        query.setSpuId(spuId);
        List<MaterialVideoDTO> videoList = TransferUtils.transfers(
                materialFacade.listSpuVideos(query), MaterialVideoDTO::new);
        if (videoList == null || videoList.isEmpty()) {
            log.debug("[goods][material-video] 商品无关联短视频 spuId={}", spuId);
        }
        return videoList;
    }

    @Override
    public List<Long> spuIdsWithVideos(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        MaterialSpuIdsRpcQuery query = new MaterialSpuIdsRpcQuery();
        query.setSpuIdList(spuIds);
        List<Long> result = materialFacade.spuIdsWithVideos(query);
        log.debug("[goods][material-video] 批量查询短视频关联完成 spuCount={} hitCount={}",
                spuIds.size(), result == null ? 0 : result.size());
        return result;
    }

    @Override
    public Map<Long, Integer> spuVideoCounts(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return Map.of();
        }
        MaterialSpuIdsRpcQuery query = new MaterialSpuIdsRpcQuery();
        query.setSpuIdList(spuIds);
        return materialFacade.spuVideoCounts(query).stream()
                .collect(Collectors.toMap(MaterialSpuVideoCountRpcVO::getSpuId,
                        MaterialSpuVideoCountRpcVO::getVideoCount));
    }

    @Override
    public void passSpuVideos(Long spuId) {
        MaterialAuditReq auditReq = new MaterialAuditReq();
        auditReq.setSpuId(spuId);
        materialFacade.passSpuVideos(auditReq);
    }

    @Override
    public MaterialVideoDTO prepareSpuImage(Long accountId, MaterialInfo material) {
        MaterialSpuImageBindRpcCommand command = new MaterialSpuImageBindRpcCommand();
        command.setAccountId(accountId);
        command.setMaterialId(material.getId());
        command.setUrl(material.getUrl());
        return TransferUtils.transfer(materialFacade.prepareSpuImage(command), MaterialVideoDTO.class);
    }

    @Override
    public void appendSpuImageRelations(Long accountId, Long spuId, List<Long> materialIds) {
        MaterialSpuImageRelationsRpcCommand command = new MaterialSpuImageRelationsRpcCommand();
        command.setAccountId(accountId);
        command.setSpuId(spuId);
        command.setMaterialIds(materialIds);
        materialFacade.appendSpuImageRelations(command);
    }
}
