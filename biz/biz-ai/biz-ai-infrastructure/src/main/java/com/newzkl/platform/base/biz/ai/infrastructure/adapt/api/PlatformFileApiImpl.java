package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.PlatformFileApi;
import com.newzkl.platform.base.biz.ai.model.storage.PlatformFileMeta;
import com.newzkl.platform.base.biz.content.facade.MaterialFileFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * 平台存储文件回读端口实现
 *
 * @author KC
 */
@Component
public class PlatformFileApiImpl implements PlatformFileApi {

    @RpcReference
    private MaterialFileFacade materialFileFacade;

    @Override
    public PlatformFileMeta verify(String url) {
        MaterialFileVO file = materialFileFacade.verify(MaterialFileRpcQuery.of(url));
        return new PlatformFileMeta(file.getSizeBytes(), file.getFormat());
    }
}