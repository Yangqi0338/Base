package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;

import java.util.List;

/**
 * SPU 短视频关联端口
 *
 * <p>素材与关联表均在 content 域, 本端口承载商品域所需的同步与读取能力</p>
 *
 * @author KC
 */
public interface MaterialVideoApi {

    /**
     * 同步 SPU 短视频绑定 (全量覆盖)
     *
     * @param accountId   账号 ID
     * @param spuId       SPU 主键
     * @param materialIds 短视频素材主键列表; null 表示不改动, 空列表表示清空
     */
    void syncSpuVideos(Long accountId, Long spuId, List<Long> materialIds);

    /**
     * 查询 SPU 绑定的短视频
     *
     * @param spuId SPU 主键
     * @return 短视频列表, 未绑定返回空列表
     */
    List<MaterialVideoDTO> listSpuVideos(Long spuId);

    /**
     * 批量判断哪些 SPU 已绑定短视频
     *
     * @param spuIds SPU 主键列表
     * @return 已绑定短视频的 SPU 主键列表
     */
    List<Long> spuIdsWithVideos(List<Long> spuIds);
}
