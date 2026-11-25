package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciChannelGoodsDTO;
import com.newzkl.platform.base.biz.market.model.query.cci.CciChannelGoodsQuery;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;

import java.util.List;

/** 市场域调用门店域铺货能力的出站端口。 */
public interface StoreGoodsApi {

    List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIds);

    Long queryGoodsIdById(Long storeGoodsId, Long channelId);

    void cancelSelected(Long goodsId, Long channelId);

    /**
     * 渠道商已选品分页 (CCI 分销活动选品弹窗)
     *
     * @param query 选品查询 (渠道商 + 名称/状态/分类筛选)
     * @return 已选 SPU 分页
     */
    Page<CciChannelGoodsDTO> pageChannelSelectedSpu(CciChannelGoodsQuery query);

    /**
     * 按渠道商与 SPU 集分页查铺货富化明细 (queryDistributions 同源)
     *
     * <p>CCI 活动商品展示与选品弹窗共用, 商品信息取渠道商铺货行而非活动快照</p>
     *
     * @param query 渠道商/SPU 集/名称/分页查询
     * @return 铺货富化明细分页, 无数据返回空分页
     */
    Page<StoreGoodsDetailRpcVO> pageChannelSpuDetail(CciChannelGoodsQuery query);
}
