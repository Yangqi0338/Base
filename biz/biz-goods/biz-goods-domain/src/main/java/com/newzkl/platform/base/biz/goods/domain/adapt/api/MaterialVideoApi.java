package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import com.newzkl.platform.base.biz.goods.model.goods.dto.video.MaterialVideoDTO;
import com.newzkl.platform.base.common.ddd.model.vo.MaterialInfo;

import java.util.List;
import java.util.Map;

/**
 * SPU 短视频关联端口
 *
 * <p>素材与关联表均在 content 域; 由内容域管理素材复制、复用与关联</p>
 *
 * @author KC
 */
public interface MaterialVideoApi {

    /**
     * 解析、复用或创建商品短视频素材
     *
     * @param accountId 商品所属账号
     * @param material 选用的素材 ID 或视频地址
     * @return 已准备的短视频素材
     */
    MaterialVideoDTO prepareSpuVideo(Long accountId, MaterialInfo material);

    /**
     * 将已准备的素材关联到新建商品
     *
     * @param accountId 商品所属账号
     * @param spuId 新建商品 ID
     * @param materialIds 已准备的素材 ID 列表
     */
    void appendSpuVideoRelations(Long accountId, Long spuId, List<Long> materialIds);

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

    /**
     * 批量统计 SPU 绑定的不同视频素材数量
     *
     * @param spuIds SPU 主键列表
     * @return SPU 主键到视频数量的映射，无绑定的 SPU 不返回对应项
     */
    Map<Long, Integer> spuVideoCounts(List<Long> spuIds);

    /**
     * 通过商品当前关联的视频素材
     *
     * @param spuId 商品主键
     */
    void passSpuVideos(Long spuId);

    /**
     * 解析、复用或创建商品图片素材
     *
     * @param accountId 商品所属账号
     * @param material  选用的素材 ID 或图片地址
     * @return 已准备的图片素材
     */
    MaterialVideoDTO prepareSpuImage(Long accountId, MaterialInfo material);

    /**
     * 将已准备的图片素材关联到新建商品
     *
     * @param accountId   商品所属账号
     * @param spuId       新建商品 ID
     * @param materialIds 已准备的素材 ID 列表
     */
    void appendSpuImageRelations(Long accountId, Long spuId, List<Long> materialIds);
}
