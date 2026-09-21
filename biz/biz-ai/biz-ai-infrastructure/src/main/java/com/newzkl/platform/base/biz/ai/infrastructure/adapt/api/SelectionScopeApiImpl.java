package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SelectionScopeApi;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;
import com.newzkl.platform.base.biz.market.facade.GoodsRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.ChannelSelectionScopeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 选品范围端口实现（跨域调用 biz-market 商品关系契约，唯一触碰他域 facade 的位置）
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class SelectionScopeApiImpl implements SelectionScopeApi {

    private final GoodsRelationFacade goodsRelationFacade;

    @Override
    public SelectionScope querySelectionScope(Long channelId) {
        ChannelSelectionScopeVO vo = goodsRelationFacade.channelSelectionScope(channelId);
        return new SelectionScope(vo.getScope(), vo.getSpuIds() != null ? vo.getSpuIds() : List.of());
    }
}
