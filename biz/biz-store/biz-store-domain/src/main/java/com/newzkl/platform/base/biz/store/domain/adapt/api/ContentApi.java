package com.newzkl.platform.base.biz.store.domain.adapt.api;

/**
 * 内容服务出站端口
 *
 * @author KC
 */
public interface ContentApi {

    /**
     * 为门店商品创建营销视频
     *
     * @param accountId 当前账号ID（渠道商）
     * @param materialId 素材ID
     * @param goodsId 门店商品记录ID（storeGoodsId）
     * @param videoCategoryId 视频分类ID（可选）
     * @return 创建的视频ID
     */
    Long createGoodsVideo(Long accountId, Long materialId, Long goodsId, Long videoCategoryId);

    /**
     * 下架营销视频
     *
     * @param videoId 视频ID
     */
    void offlineGoodsVideo(Long videoId);
}
