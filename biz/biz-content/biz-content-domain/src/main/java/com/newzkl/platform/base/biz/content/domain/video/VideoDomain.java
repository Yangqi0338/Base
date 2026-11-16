package com.newzkl.platform.base.biz.content.domain.video;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 视频领域服务
 *
 * @author KC
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class VideoDomain {

    private final VideoRepository videoRepository;
    private final MaterialRepository materialRepository;

    /**
     * 为门店商品创建营销视频
     *
     * <p>从素材库获取视频信息，创建商品视频记录</p>
     *
     * @param accountId 当前账号ID（渠道商）
     * @param materialId 素材ID
     * @param goodsId 门店商品记录ID（storeGoodsId）
     * @param videoCategoryId 视频分类ID（可选）
     * @return 创建的视频ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long createGoodsVideo(Long accountId, Long materialId, Long goodsId, Long videoCategoryId) {
        // 1. 查询素材
        List<MaterialDTO> materials = materialRepository.listByIds(accountId, List.of(materialId));
        ThrowsException.isTrue(materials.isEmpty(), BaseErrorCode.NODATA, "素材不存在");
        MaterialDTO material = materials.get(0);
        ThrowsException.isTrue(material.getMediaType() != MaterialEnum.MediaType.VIDEO,
                BaseErrorCode.PARAM, "素材类型必须是视频");

        // 2. 检查是否已存在商品视频
        VideoDTO existing = videoRepository.findByGoodsId(goodsId);
        if (existing != null) {
            // 换绑：删除旧视频，创建新视频
            videoRepository.deleteById(existing.getId());
            log.info("换绑商品视频: goodsId={}, oldVideoId={}, oldMaterialId={}",
                    goodsId, existing.getId(), existing.getMaterialId());
        }

        // 3. 生成封面URL
        String coverUrl = material.getUrl() + QiniuProperties.VIDEO_FRAME_RULE;

        // 4. 创建商品视频
        VideoDTO video = VideoDTO.builder()
                .issuerId(accountId)
                .type(VideoEnum.Type.GOODS_VIDEO)
                .isVisible(CommonEnum.YesOrNo.YES)
                .materialId(materialId)
                .goodsId(goodsId)
                .videoUrl(material.getUrl())
                .videoCoverUrl(coverUrl)
                .categoryId(videoCategoryId != null ? videoCategoryId : MaterialProperties.TRANSFER_VIDEO_DEFAULT_CATEGORY_ID)
                .name(material.getName())  // 复用素材名称
                .build();

        VideoDTO saved = videoRepository.saveAndReturn(video);
        log.info("创建商品视频成功: videoId={}, accountId={}, materialId={}, goodsId={}",
                saved.getId(), accountId, materialId, goodsId);
        return saved.getId();
    }

    /**
     * 下架商品营销视频
     *
     * <p>视频已不存在时视为已下架, 保证重复下架与失效引用清理的幂等性</p>
     *
     * @param videoId 视频ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void offlineGoodsVideo(Long videoId) {
        VideoDTO video = videoRepository.getById(videoId);
        if (video == null) {
            log.info("商品视频已不存在, 跳过下架: videoId={}", videoId);
            return;
        }

        videoRepository.deleteById(videoId);
        log.info("下架商品视频成功: videoId={}, goodsId={}", videoId, video.getGoodsId());
    }
}
