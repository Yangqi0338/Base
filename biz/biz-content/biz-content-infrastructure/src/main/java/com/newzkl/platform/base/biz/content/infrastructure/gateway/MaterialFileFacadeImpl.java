package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.facade.MaterialFileFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileRpcQuery1;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileVO;
import com.newzkl.platform.base.biz.content.model.material.MaterialFileMeta;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 素材库跨域服务实现
 *
 * <p>素材库对外发布入口, 复用域内 {@code MaterialFileApi} 的存储回读能力,
 * 将域内回读结果收敛为跨域契约视图输出; 已登记来源业务号直接读素材仓储端口</p>
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class MaterialFileFacadeImpl implements MaterialFileFacade {

    private final MaterialFileApi materialFileApi;
    private final MaterialRepository materialRepository;

    @Override
    public MaterialFileVO verify(MaterialFileRpcQuery query) {
        String url = query.getUrl();
        MaterialFileMeta meta = materialFileApi.verify(url);
        return new MaterialFileVO(meta.getKey(), meta.getSizeBytes(), meta.getFormat());
    }

    @Override
    public List<String> registeredSourceBizNos(MaterialFileRpcQuery1 query) {
        return materialRepository.existsSourceBizNos(query.getAccountId(), query.getSourceBizNos());
    }
}
