package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoMaterialImportCommand;
import com.newzkl.platform.base.biz.content.facade.MaterialFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialAiVideoImportRpcCommand;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileRpcQuery1;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 素材库导入状态查询端口实现
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class MaterialImportApiImpl implements MaterialImportApi {

    @RpcReference
    private MaterialFacade materialFacade;

    @Override
    public List<String> importedTaskNos(Long accountId, List<String> taskNos) {
        return materialFacade.registeredSourceBizNos(MaterialFileRpcQuery1.of(accountId, taskNos));
    }

    @Override
    public void importSpuVideo(AiVideoMaterialImportCommand command) {
        MaterialAiVideoImportRpcCommand rpc = new MaterialAiVideoImportRpcCommand();
        rpc.setAccountId(command.getAccountId());
        rpc.setSpuId(command.getSpuId());
        rpc.setTaskNo(command.getTaskNo());
        rpc.setUrl(command.getUrl());
        rpc.setDurationMs(command.getDurationMs());
        materialFacade.importAiSpuVideo(rpc);
    }
}
