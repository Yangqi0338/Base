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
 * <p>素材库已迁至 content 域, 本类只做跨域适配: 经 {@code MaterialFileFacade} 取素材域回读结果,
 * 映射为本域 {@code PlatformFileMeta}; 跨域仅在此触碰 content 域 facade</p>
 *
 * @author Reach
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