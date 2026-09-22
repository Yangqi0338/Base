package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuPoolApi;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 平台商品池端口实现（跨域调用 biz-goods 商品契约，唯一触碰他域 facade 的位置）
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class SpuPoolApiImpl implements SpuPoolApi {

    private final ISpuFacade spuFacade;

    @Override
    public List<Long> pageSpuIds(Long lastSpuId, Integer size) {
        return spuFacade.pageSuccAuditSpuIds(lastSpuId, size);
    }
}