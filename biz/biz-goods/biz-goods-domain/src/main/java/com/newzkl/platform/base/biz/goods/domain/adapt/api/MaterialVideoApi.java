package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;

import java.util.List;

/**
 * SPU 短视频关联端口
 *
 * <p>素材与关联表均在 content 域; 商品短视频绑定在素材上传时完成, 本端口只保留读取能力</p>
 *
 * @author KC
 */
public interface MaterialVideoApi {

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
