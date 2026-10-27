package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.content.facade.MaterialFileFacade;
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
    private MaterialFileFacade materialFileFacade;

    @Override
    public List<String> importedTaskNos(Long accountId, List<String> taskNos) {
        return materialFileFacade.registeredSourceBizNos(MaterialFileRpcQuery1.of(accountId, taskNos));
    }
}
