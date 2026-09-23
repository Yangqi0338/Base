package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.facade.GoodsRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.ChannelSelectionScopeVO;
import com.newzkl.platform.base.biz.market.model.dto.relation.ChannelSelectionScopeDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品关系域对外契约实现（inbound provider）
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class GoodsRelationProvider implements GoodsRelationFacade {

    private final GoodsRelationDomain goodsRelationDomain;

    @Override
    public ChannelSelectionScopeVO filterSelectionScope(Long channelId, List<Long> spuIds) {
        ChannelSelectionScopeDTO dto = goodsRelationDomain.filterSelectionScope(channelId, spuIds);
        ChannelSelectionScopeVO vo = new ChannelSelectionScopeVO();
        vo.setScope(dto.getScope());
        vo.setSpuIds(dto.getSpuIds());
        return vo;
    }
}
