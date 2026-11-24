package com.newzkl.platform.base.biz.content.domain.video.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.entity.VideoStatContextDTO;
import com.newzkl.platform.base.biz.content.model.event.VideoReferenceCreatedEvent;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.query.MaterialRelationQuery;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商品视频领域服务实现
 */
@Service("videoDomain")
@Slf4j
@RequiredArgsConstructor
public class VideoDomainImpl implements VideoDomain {

    private final VideoRepository videoRepository;
    private final MaterialRepository materialRepository;
    private final MaterialRelationRepository materialRelationRepository;
    private final MessageApi messageApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGoodsVideo(Long accountId, Long materialId, Long goodsId, Long spuId, Long supplierId,
                                 Long videoCategoryId) {
        MaterialQuery materialQuery = new MaterialQuery();
        materialQuery.setIdList(List.of(materialId));
        List<MaterialDTO> materials = materialRepository.list(materialQuery);
        ThrowsException.isTrue(materials.isEmpty(), BaseErrorCode.NODATA, "素材不存在");
        MaterialDTO material = materials.getFirst();
        ThrowsException.isTrue(material.getMediaType() != MaterialEnum.MediaType.VIDEO
                        || material.getBizType() != MaterialEnum.BizType.SPU_VIDEO,
                BaseErrorCode.PARAM, "素材类型必须是商品短视频");
        ThrowsException.isTrue(material.getAuditState() != AuditEnum.State.SUCCESS,
                BaseErrorCode.PARAM, "素材必须审核通过");
        if (!supplierId.equals(material.getAccountId())) {
            throw new BusinessException(BaseErrorCode.NO_AUTH, "素材与商品供应商不一致");
        }
        MaterialRelationQuery relationQuery = new MaterialRelationQuery();
        relationQuery.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        relationQuery.setBizId(spuId);
        relationQuery.setMaterialId(materialId);
        List<MaterialRelationDTO> relations = materialRelationRepository.list(relationQuery);
        ThrowsException.isTrue(relations.isEmpty(), BaseErrorCode.PARAM, "素材未关联该商品");
        MaterialRelationExpandVO relationExpand = relations.getFirst().getExpand();

        VideoQuery currentQuery = new VideoQuery();
        currentQuery.setGoodsId(goodsId);
        currentQuery.setState(VideoEnum.State.NORMAL);
        currentQuery.setLimit(1);
        List<VideoDTO> currentVideos = videoRepository.getVideoList(currentQuery);
        if (!currentVideos.isEmpty()) {
            VideoDTO existing = currentVideos.getFirst();
            VideoQuery unbindQuery = new VideoQuery();
            unbindQuery.setId(existing.getId());
            videoRepository.updateState(unbindQuery, VideoEnum.State.UNBOUND);
            log.info("换绑商品视频: goodsId={}, oldVideoId={}, oldMaterialId={}",
                    goodsId, existing.getId(), existing.getMaterialId());
        }

        String coverUrl = material.getUrl() + QiniuProperties.VIDEO_FRAME_RULE;
        VideoReq video = new VideoReq();
        video.setName(material.getName());
        video.setDescription(material.getDescription());
        video.setSpuName(relationExpand == null ? null : relationExpand.getVideoShowSpuName());
        video.setCategoryId(videoCategoryId != null ? videoCategoryId : MaterialProperties.transferVideoDefaultCategoryId);
        video.setVideoUrl(material.getUrl());
        video.setVideoCoverUrl(coverUrl);
        video.setIssuerId(accountId);
        video.setType(VideoEnum.Type.GOODS_VIDEO);
        video.setMaterialId(materialId);
        video.setSupplierId(supplierId);
        video.setSpuId(spuId);
        video.setGoodsId(goodsId);

        VideoDTO saved = videoRepository.save(video);
        messageApi.publishVideoReferenceCreated(new VideoReferenceCreatedEvent(saved.getId(), materialId, supplierId,
                LocalDateTime.now()));
        log.info("创建商品视频成功: videoId={}, accountId={}, materialId={}, goodsId={}",
                saved.getId(), accountId, materialId, goodsId);
        return saved.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offlineGoodsVideo(Long videoId) {
        VideoQuery videoQuery = new VideoQuery();
        videoQuery.setId(videoId);
        VideoDTO video = videoRepository.detail(videoQuery);
        ThrowsException.isTrue(video == null, BaseErrorCode.NODATA, "视频不存在");

        if (video.getState() != VideoEnum.State.UNBOUND) {
            VideoQuery query = new VideoQuery();
            query.setId(videoId);
            videoRepository.updateState(query, VideoEnum.State.UNBOUND);
        }
        log.info("下架商品视频成功: videoId={}, goodsId={}", videoId, video.getGoodsId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncMaterialDisplay(Long materialId) {
        MaterialQuery materialQuery = new MaterialQuery();
        materialQuery.setId(materialId);
        MaterialDTO material = materialRepository.detail(materialQuery);
        if (material == null || material.getMediaType() != MaterialEnum.MediaType.VIDEO
                || material.getBizType() != MaterialEnum.BizType.SPU_VIDEO) {
            return;
        }
        MaterialRelationQuery relationQuery = new MaterialRelationQuery();
        relationQuery.setMaterialId(materialId);
        relationQuery.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        Map<Long, MaterialRelationDTO> relations = materialRelationRepository.list(relationQuery).stream()
                .filter(relation -> relation.getBizId() != null)
                .collect(Collectors.toMap(MaterialRelationDTO::getBizId, relation -> relation, (left, right) -> left));
        VideoQuery videoQuery = new VideoQuery();
        videoQuery.setMaterialId(materialId);
        videoQuery.setState(VideoEnum.State.NORMAL);
        for (VideoDTO video : videoRepository.getVideoList(videoQuery)) {
            MaterialRelationDTO relation = relations.get(video.getSpuId());
            if (relation == null) {
                continue;
            }
            MaterialRelationExpandVO expand = relation.getExpand();
            String spuName = expand == null ? null : expand.getVideoShowSpuName();
            if (Objects.equals(video.getName(), material.getName())
                    && Objects.equals(video.getDescription(), material.getDescription())
                    && Objects.equals(video.getSpuName(), spuName)) {
                continue;
            }
            VideoReq update = new VideoReq();
            update.setId(video.getId());
            update.setName(material.getName());
            update.setDescription(material.getDescription());
            update.setSpuName(spuName);
            videoRepository.update(update);
        }
    }

    @Override
    public VideoStatContextDTO statContext(Long videoId) {
        if (videoId == null) {
            return null;
        }
        VideoQuery query = new VideoQuery();
        query.setId(videoId);
        VideoDTO video = videoRepository.detail(query);
        if (video == null) {
            return null;
        }
        VideoStatContextDTO context = new VideoStatContextDTO();
        context.setVideoId(video.getId());
        context.setMaterialId(video.getMaterialId());
        context.setSpuId(video.getSpuId());
        context.setSupplierId(video.getSupplierId());
        if (video.getMaterialId() != null) {
            MaterialQuery materialQuery = new MaterialQuery();
            materialQuery.setId(video.getMaterialId());
            MaterialDTO material = materialRepository.detail(materialQuery);
            context.setDurationMs(material == null ? null : material.getDurationMs());
        }
        return context;
    }
}
