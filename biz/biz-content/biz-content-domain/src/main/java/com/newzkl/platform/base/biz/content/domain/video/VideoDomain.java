package com.newzkl.platform.base.biz.content.domain.video;

import com.newzkl.platform.base.biz.content.model.entity.VideoStatContextDTO;

/**
 * 商品视频领域服务
 *
 * @author KC
 */
public interface VideoDomain {

    /**
     * 为门店商品创建营销视频
     *
     * <p>从素材库获取视频信息，创建商品视频记录</p>
     *
     * @param accountId 当前账号ID（渠道商）
     * @param materialId 素材ID
     * @param goodsId 门店商品记录ID（storeGoodsId）
     * @param spuId 平台商品ID
     * @param supplierId 供应商ID
     * @param videoCategoryId 视频分类ID（可选）
     * @return 创建的视频ID
     */
    Long createGoodsVideo(Long accountId, Long materialId, Long goodsId, Long spuId, Long supplierId,
                          Long videoCategoryId);

    /**
     * 下架商品营销视频
     *
     * <p>视频已不存在时视为已下架, 保证重复下架与失效引用清理的幂等性</p>
     *
     * @param videoId 视频ID
     */
    void offlineGoodsVideo(Long videoId);

    /**
     * 同步素材最新展示信息到正常关联视频
     *
     * @param materialId 素材主键
     */
    void syncMaterialDisplay(Long materialId);

    /**
     * 查询视频统计上下文
     *
     * @param videoId 视频主键
     * @return 双维度标识、归属和服务端时长，视频不存在返回 null
     */
    VideoStatContextDTO statContext(Long videoId);
}
