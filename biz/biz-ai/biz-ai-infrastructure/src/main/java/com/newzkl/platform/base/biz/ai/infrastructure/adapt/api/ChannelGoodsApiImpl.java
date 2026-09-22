package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.ChannelGoodsApi;
import com.newzkl.platform.base.biz.ai.model.goods.ChannelGoodsRecord;
import com.newzkl.platform.base.biz.market.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.market.facade.model.ChannelGoodsRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 渠道商在售铺货记录端口实现（跨域调用 biz-market 铺货契约，唯一跨域触碰点）
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class ChannelGoodsApiImpl implements ChannelGoodsApi {

    private final StoreGoodsFacade storeGoodsFacade;

    @Override
    public List<ChannelGoodsRecord> listListedRecords(List<Long> spuIds, Integer limit) {
        if (CollUtil.isEmpty(spuIds)) {
            return new ArrayList<>();
        }
        List<ChannelGoodsRecordVO> recordList = storeGoodsFacade.listListedRecords(spuIds, limit);
        if (CollUtil.isEmpty(recordList)) {
            return new ArrayList<>();
        }
        List<ChannelGoodsRecord> result = new ArrayList<>(recordList.size());
        for (ChannelGoodsRecordVO vo : recordList) {
            result.add(new ChannelGoodsRecord(vo.getStoreGoodsId(), vo.getSpuId(), vo.getChannelId(),
                    vo.getStoreId(), vo.getSellPriceCent()));
        }
        return result;
    }
}