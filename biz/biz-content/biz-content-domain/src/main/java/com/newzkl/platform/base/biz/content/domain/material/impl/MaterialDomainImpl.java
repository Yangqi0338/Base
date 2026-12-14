package com.newzkl.platform.base.biz.content.domain.material.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.CacheApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoCountRpcVO;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.entity.*;
import com.newzkl.platform.base.biz.content.model.event.MaterialCreatedEvent;
import com.newzkl.platform.base.biz.content.model.event.MaterialRelationCreatedEvent;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.query.MaterialRelationQuery;
import com.newzkl.platform.base.biz.content.model.query.MaterialSpuStatQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialCapacityRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialSpuStatRes;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadItemReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.req.ProjectSaveReq.ProjectVideoReq;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.res.SpuSimpleVO;
import com.newzkl.platform.base.biz.content.model.res.MaterialVideoInfo;
import com.newzkl.platform.base.biz.content.model.vo.MaterialRelationExpandVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 素材库领域服务实现
 */
@Service("materialDomain")
@RequiredArgsConstructor
public class MaterialDomainImpl implements MaterialDomain {

    private final MaterialRepository repository;
    private final MaterialFileApi fileApi;
    private final MaterialRelationRepository materialRelationRepository;
    private final SpuInfoApi spuInfoApi;
    private final VideoRepository videoRepository;
    private final MessageApi messageApi;
    private final FolderApi folderApi;
    private final CacheApi cacheApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MaterialVideoVO copyOrCreateVideo(Long accountId, MaterialEnum.BizType targetBizType,
                                             Long materialId, String url) {
        if (accountId == null || targetBizType == null) {
            return null;
        }
        MaterialDTO source = loadVideoSource(accountId, materialId);
        // 显式传入的 URL 优先。未传时沿用源素材地址
        String targetUrl = StrUtil.isNotBlank(url) ? url : source.getUrl();
        if (StrUtil.isBlank(targetUrl)) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材视频地址不能为空");
        }
        // 业务类型和地址都一致时直接复用源素材，保留审核状态
        boolean urlSame = targetUrl.equals(source.getUrl());
        boolean bizTypeSame = targetBizType == source.getBizType();
        if (bizTypeSame && urlSame) {
            return TransferUtils.transfer(source, MaterialVideoVO.class);
        }
        // 目标业务类型已有相同地址时，直接复用已有素材
        MaterialDTO target = materialByUrl(accountId, targetBizType, targetUrl);
        if (target == null) {
            // 没有可复用的素材时，先检查素材数量，再准备保存
            MaterialProperties.validateCount(MaterialEnum.MediaType.VIDEO, 1, () -> ordinaryCount(accountId));
            target = prepareVideoMaterial(source, accountId, targetBizType, targetUrl, urlSame);
            resetAuditState(target);
            saveVideoMaterial(target, bizTypeSame);
        }
        return TransferUtils.transfer(target, MaterialVideoVO.class);
    }

    private MaterialDTO loadVideoSource(Long accountId, Long materialId) {
        // 未指定素材 ID 时，用空模板承接 URL 创建
        MaterialDTO source = new MaterialDTO();
        if (materialId != null) {
            MaterialQuery query = accountQuery(accountId);
            query.setId(materialId);
            query.setMediaType(MaterialEnum.MediaType.VIDEO);
            source = repository.detail(query);
            ThrowsException.isNull(source, "素材");
        }
        return source;
    }

    private MaterialDTO prepareVideoMaterial(MaterialDTO target, Long accountId, MaterialEnum.BizType targetBizType,
                                             String targetUrl, boolean urlSame) {
        target.setMediaType(MaterialEnum.MediaType.VIDEO);
        target.setUrl(targetUrl);
        target.setBizType(targetBizType);
        target.setAccountId(accountId);
        if (target.getSource() == null) {
            target.setSource(MaterialEnum.Source.LOCAL);
        }
        // 地址变化时重新校验文件。同地址复制时沿用原视频的元数据
        if (!urlSame) {
            refreshVideoMetadata(target, targetUrl, accountId);
        }
        return target;
    }

    private void refreshVideoMetadata(MaterialDTO target, String targetUrl, Long accountId) {
        MaterialFileMeta meta = fileApi.verify(targetUrl);
        String format = MaterialProperties.normalizeFormat(meta.getFormat());
        MaterialProperties.validateVideo(format, meta.getSizeBytes());
        target.setFormat(format);
        target.setSizeBytes(meta.getSizeBytes());

        MaterialUploadItemReq materialUploadItemReq = new MaterialUploadItemReq();
        materialUploadItemReq.setName(target.getName());
        materialUploadItemReq.setUrl(targetUrl);
        target.setName(MaterialProperties.resolveName(materialUploadItemReq, meta, this.displayNames(accountId)));
        // 新地址未提供这些字段，清除旧视频的值
        target.setWidth(null);
        target.setHeight(null);
        target.setDurationMs(null);
        target.setCoverUrl(null);
    }

    private void saveVideoMaterial(MaterialDTO target, boolean bizTypeSame) {
        if (bizTypeSame) {
            // 同业务类型换地址时更新原素材，保留素材 ID
            if (repository.updateContent(target) == 0) {
                throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
            }
        } else {
            // 跨业务复制或按 URL 创建时插入，由仓储回填新素材 ID
            repository.save(target);
            publishMaterialCreated(target);
        }
    }

    @Override
    public MaterialVideoVO copyOrCreateSpuMaterial(Long accountId, MaterialEnum.MediaType mediaType,
                                                   Long materialId, String url) {
        if (accountId == null || mediaType == null) {
            return null;
        }
        MaterialEnum.BizType bizType = mediaType == MaterialEnum.MediaType.IMAGE
                ? null
                : MaterialEnum.BizType.SPU_VIDEO;
        return mediaType == MaterialEnum.MediaType.IMAGE
                ? copyOrCreateImage(accountId, bizType, materialId, url)
                : copyOrCreateVideo(accountId, bizType, materialId, url);
    }

    private MaterialVideoVO copyOrCreateImage(Long accountId, MaterialEnum.BizType targetBizType,
                                              Long materialId, String url) {
        MaterialDTO source = loadImageSource(accountId, materialId);
        String targetUrl = StrUtil.isNotBlank(url) ? url : source.getUrl();
        if (StrUtil.isBlank(targetUrl)) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材图片地址不能为空");
        }
        boolean urlSame = targetUrl.equals(source.getUrl());
        boolean bizTypeSame = targetBizType == source.getBizType();
        if (bizTypeSame && urlSame) {
            return TransferUtils.transfer(source, MaterialVideoVO.class);
        }
        MaterialDTO target = materialByUrl(accountId, targetBizType, targetUrl);
        if (target == null) {
            MaterialProperties.validateCount(MaterialEnum.MediaType.IMAGE, 1, () -> ordinaryCount(accountId));
            target = prepareImageMaterial(source, accountId, targetBizType, targetUrl, urlSame);
            resetAuditState(target);
            saveImageMaterial(target, bizTypeSame);
        }
        return TransferUtils.transfer(target, MaterialVideoVO.class);
    }

    private MaterialDTO loadImageSource(Long accountId, Long materialId) {
        MaterialDTO source = new MaterialDTO();
        if (materialId != null) {
            MaterialQuery query = accountQuery(accountId);
            query.setId(materialId);
            query.setMediaType(MaterialEnum.MediaType.IMAGE);
            source = repository.detail(query);
            ThrowsException.isNull(source, "素材");
        }
        return source;
    }

    private MaterialDTO prepareImageMaterial(MaterialDTO target, Long accountId, MaterialEnum.BizType targetBizType,
                                             String targetUrl, boolean urlSame) {
        target.setMediaType(MaterialEnum.MediaType.IMAGE);
        target.setUrl(targetUrl);
        target.setBizType(targetBizType);
        target.setAccountId(accountId);
        if (target.getSource() == null) {
            target.setSource(MaterialEnum.Source.LOCAL);
        }
        if (!urlSame) {
            refreshImageMetadata(target, targetUrl, accountId);
        }
        return target;
    }

    private void refreshImageMetadata(MaterialDTO target, String targetUrl, Long accountId) {
        MaterialFileMeta meta = fileApi.verify(targetUrl);
        String format = MaterialProperties.normalizeFormat(meta.getFormat());
        MaterialProperties.validateImage(format, meta.getSizeBytes());
        target.setFormat(format);
        target.setSizeBytes(meta.getSizeBytes());

        MaterialUploadItemReq materialUploadItemReq = new MaterialUploadItemReq();
        materialUploadItemReq.setName(target.getName());
        materialUploadItemReq.setUrl(targetUrl);
        target.setName(MaterialProperties.resolveName(materialUploadItemReq, meta, this.displayNames(accountId)));
        // 图片无需视频字段
        target.setWidth(null);
        target.setHeight(null);
        target.setDurationMs(null);
        target.setCoverUrl(null);
    }

    private void saveImageMaterial(MaterialDTO target, boolean bizTypeSame) {
        if (bizTypeSame && target.getId() != null) {
            if (repository.updateContent(target) == 0) {
                throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
            }
        } else {
            repository.save(target);
            publishMaterialCreated(target);
        }
    }

    private void publishMaterialCreated(MaterialDTO material) {
        messageApi.publishCreated(new MaterialCreatedEvent(material.getId(), material.getAccountId(),
                LocalDateTime.now(), material.getFolderId()));
    }

    private void publishRelationsCreated(Long accountId, List<MaterialRelationDTO> relations) {
        if (CollUtil.isEmpty(relations)) {
            return;
        }
        List<MaterialRelationCreatedEvent.Item> items = relations.stream()
                .map(relation -> new MaterialRelationCreatedEvent.Item(relation.getMaterialId(), relation.getBizId()))
                .toList();
        messageApi.publishRelationsCreated(new MaterialRelationCreatedEvent(accountId, LocalDateTime.now(), items));
    }

    private void resetAuditState(MaterialDTO material) {
//        boolean requiresAudit = material.getBizType() == MaterialEnum.BizType.SPU_VIDEO;
        material.setAuditState(AuditEnum.State.SUCCESS);
        material.setAuditTime(LocalDateTime.now());
//        material.setAuditState(requiresAudit ? AuditEnum.State.AUDITING : AuditEnum.State.SUCCESS);
//        material.setAuditTime(requiresAudit ? null : LocalDateTime.now());
        material.setLastRefuseReason(null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MaterialUploadRes uploadSpuVideo(Long accountId, SpuVideoUploadReq req) {
        MaterialUploadReq uploadReq = new MaterialUploadReq();
        uploadReq.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        uploadReq.setItems(List.of(req.getItem()));
        uploadReq.setMediaType(MaterialEnum.MediaType.VIDEO);

        MaterialUploadRes result = save(accountId, uploadReq, MaterialEnum.Source.LOCAL);
        List<Long> spuIdList = req.getSpuIdList();
        if (CollUtil.isNotEmpty(result.getMaterials()) && CollUtil.isNotEmpty(spuIdList)) {
            Long materialId = result.getMaterials().get(0).getId();

            List<SpuSimpleDTO> spuList = spuInfoApi.listByIds(accountId, spuIdList);
            Map<Long, SpuSimpleDTO> spuMap = spuList.stream().collect(CommonUtil.toMap(SpuSimpleDTO::getId));
            List<MaterialRelationDTO> relations = new ArrayList<>(spuIdList.size());
            AtomicInteger index = new AtomicInteger(0);
            spuIdList.forEach((spuId)-> {
                SpuSimpleDTO spu = spuMap.get(spuId);
                if (spu == null) {
                    throw new BusinessException(BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
                }
                MaterialRelationDTO relationDTO = new MaterialRelationDTO();
                relationDTO.setMaterialId(materialId);
                relationDTO.setBizId(spuId);
                relationDTO.setType(MaterialEnum.BizType.SPU_VIDEO);
                relationDTO.setSort(index.getAndIncrement());
                MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
                expand.setMaterialName(result.getMaterials().getFirst().getName());
                expand.setVideoShowSpuName(req.getItem().getVideoShowSpuName());
                relationDTO.setExpand(expand);
                relations.add(relationDTO);
            });
            MaterialRelationQuery deleteQuery = new MaterialRelationQuery();
            deleteQuery.setMaterialId(materialId);
            deleteQuery.setBizType(MaterialEnum.BizType.SPU_VIDEO);
            materialRelationRepository.delete(deleteQuery);
            materialRelationRepository.insertBatch(relations);
            publishRelationsCreated(accountId, relations);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void passAudit(Long materialId) {
        requireShortVideo(materialId);
        markAuditPassed(materialId, List.of(AuditEnum.State.AUDITING), LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refuseAudit(Long materialId, String reason) {
        MaterialDTO material = requireShortVideo(materialId);
        repository.updateAuditState(materialId, AuditEnum.State.FAIL,
                List.of(AuditEnum.State.AUDITING), LocalDateTime.now(), reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void passSpuVideos(Long spuId) {
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setBizId(spuId);
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        List<Long> materialIds = materialRelationRepository.list(query)
                .stream().map(MaterialRelationDTO::getMaterialId).filter(Objects::nonNull).distinct().toList();
        if (materialIds.isEmpty()) {
            return;
        }
        LocalDateTime auditTime = LocalDateTime.now();
        for (Long materialId : materialIds) {
            markAuditPassed(materialId,
                    List.of(AuditEnum.State.CUSTOM, AuditEnum.State.AUDITING, AuditEnum.State.FAIL), auditTime);
        }
    }

    private void markAuditPassed(Long materialId, List<AuditEnum.State> expectedStates, LocalDateTime auditTime) {
        repository.updateAuditState(materialId, AuditEnum.State.SUCCESS, expectedStates, auditTime, null);
    }

    private MaterialDTO requireShortVideo(Long materialId) {
        MaterialQuery query = new MaterialQuery();
        query.setId(materialId);
        query.setMediaType(MaterialEnum.MediaType.VIDEO);
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        MaterialDTO material = repository.detail(query);

        ThrowsException.isNull(material, "素材");
        return material;
    }

    @Override
    public MaterialUploadRes upload(Long accountId, MaterialUploadReq req) {
        return save(accountId, req, resolveSource(req));
    }

    /**
     * 登记素材, 来源由调用方指定
     *
     * <p>批量与容量超限整批拒绝; 单条校验失败只影响该条, 其余继续入库</p>
     *
     * @param accountId 账号 ID
     * @param req       登记请求
     * @param source    素材来源
     * @return 成功与失败明细
     * @throws BusinessException 媒体类型非法、批量超限或容量已满时抛出
     */
    private MaterialUploadRes save(Long accountId, MaterialUploadReq req,
                                   MaterialEnum.Source source) {
        MaterialEnum.MediaType mediaType = req.getMediaType();
        List<MaterialUploadItemReq> items = req.getItems();
        String sourceBizNo = source == MaterialEnum.Source.AI ? req.getSourceBizNo() : null;
        // 检查数量
        MaterialProperties.validateCount(mediaType, items.size(), ()-> ordinaryCount(accountId));

        Set<String> storedUrls = new HashSet<>(this.existingUrls(accountId, req.getBizType(),
                items.stream().map(MaterialUploadItemReq::getUrl).distinct().toList()));
        List<String> displayNames = this.displayNames(accountId);
        // 文件夹只归档普通素材; 业务素材不进文件夹
        Long folderId = req.getBizType() == null ? folderApi.resolve(accountId, req.getFolderId()) : null;
        Set<String> batchUrls = new HashSet<>();
        List<MaterialRes> materials = new ArrayList<>(items.size());
        List<MaterialUploadRes.Failure> failures = new ArrayList<>();
        for (MaterialUploadItemReq item : items) {
            String url = item.getUrl();
            if (!batchUrls.add(url) || storedUrls.contains(url)) {
                failures.add(new MaterialUploadRes.Failure(url, "素材已存在"));
                continue;
            }
            try {
                MaterialFileMeta meta = fileApi.verify(url);
                String format = resolveFormat(meta, item);
                long sizeBytes = meta.getSizeBytes() != null ? meta.getSizeBytes()
                        : item.getSizeBytes() != null ? item.getSizeBytes() : 0L;
                MaterialProperties.validate(mediaType, format, sizeBytes, item.getDurationMs());

                MaterialDTO material = TransferUtils.transfer(item, MaterialDTO.class);
                material.setAccountId(accountId);
                material.setMediaType(mediaType);
                material.setSource(source);
                material.setSourceBizNo(sourceBizNo);
                material.setBizType(req.getBizType());
                material.setFolderId(folderId);
                resetAuditState(material);
                material.setName(MaterialProperties.resolveName(item, meta, displayNames));
                material.setFormat(format);
                material.setSizeBytes(sizeBytes);
                repository.save(material);
                publishMaterialCreated(material);
                materials.add(toRes(material));
            } catch (BusinessException e) {
                failures.add(new MaterialUploadRes.Failure(url, e.getMessage()));
            }
        }
        if (folderId != null && !materials.isEmpty()) {
            folderApi.publishCount(accountId, Map.of(folderId, materials.size()));
        }
        return new MaterialUploadRes(materials, failures);
    }

    /**
     * 取请求对应的素材来源
     *
     * @param req 上传请求
     * @return 携带来源业务号为 AI 生成, 否则为本地上传
     */
    private MaterialEnum.Source resolveSource(MaterialUploadReq req) {
        String sourceBizNo = req.getSourceBizNo();
        return sourceBizNo == null || sourceBizNo.isBlank() ? MaterialEnum.Source.LOCAL : MaterialEnum.Source.AI;
    }

    @Override
    public Page<MaterialRes> page(MaterialQuery query) {
        if (CollUtil.isNotEmpty(query.getSpuIdList())) {
            // 按关联商品筛选: 先取商品引用关系的素材主键, 与已有主键条件取交集
            MaterialRelationQuery relationQuery = new MaterialRelationQuery();
            relationQuery.setBizType(MaterialEnum.BizType.SPU_MATERIAL);
            relationQuery.setBizIds(query.getSpuIdList());
            List<Long> relatedIds = materialRelationRepository.list(relationQuery).stream()
                    .map(MaterialRelationDTO::getMaterialId).filter(Objects::nonNull).collect(Collectors.toList());
            CollUtil.addAll(relatedIds, query.getIdList());
            if (relatedIds.isEmpty()) {
                return new Page<>();
            }
            query.setIdList(CollUtil.distinct(relatedIds));
            // 记录 SPU 访问时间到 Redis
            recordSpuAccess(query.getAccountId(), query.getMediaType(), query.getFolderId(), query.getSpuIdList());
        }
        Page<MaterialDTO> page = repository.page(query);
        Page<MaterialRes> result = TransferUtils.transferPage(page, this::toRes);
        fillExpandVO(result.getRecords());
        fillFirstSpu(query.getAccountId(), result.getRecords());
        return result;
    }

    /**
     * 回填列表首个关联商品
     *
     * <p>普通素材取商品引用关系, 商品短视频取短视频关系; 按关系 sort/id 升序取首条, 商品信息实时批量查询</p>
     *
     * @param accountId 当前账号 ID
     * @param records   列表记录
     */
    private void fillFirstSpu(Long accountId, List<MaterialRes> records) {
        Map<MaterialEnum.BizType, List<Long>> idsByType = new HashMap<>();
        for (MaterialRes res : records) {
            MaterialEnum.BizType relationType = spuRelationType(res.getBizType());
            if (relationType != null && res.getId() != null) {
                idsByType.computeIfAbsent(relationType, key -> new ArrayList<>()).add(res.getId());
            }
        }
        if (idsByType.isEmpty()) {
            return;
        }
        Map<Long, Long> firstSpuIdByMaterial = new HashMap<>();
        idsByType.forEach((type, ids) -> {
            MaterialRelationQuery relationQuery = new MaterialRelationQuery();
            relationQuery.setBizType(type);
            relationQuery.setMaterialIds(ids);
            for (MaterialRelationDTO relation : materialRelationRepository.list(relationQuery)) {
                if (relation.getMaterialId() != null && relation.getBizId() != null) {
                    firstSpuIdByMaterial.putIfAbsent(relation.getMaterialId(), relation.getBizId());
                }
            }
        });
        Map<Long, SpuSimpleVO> spuMap = spuMap(accountId, firstSpuIdByMaterial.values().stream().distinct().toList());
        for (MaterialRes res : records) {
            Long spuId = firstSpuIdByMaterial.get(res.getId());
            if (spuId != null) {
                res.setFirstSpu(spuMap.get(spuId));
            }
        }
    }

    /**
     * 素材业务类型对应的商品关系类型
     *
     * @param bizType 素材业务类型
     * @return 普通素材为商品引用关系, 商品短视频为短视频关系, 其余无商品关系返回 null
     */
    private MaterialEnum.BizType spuRelationType(MaterialEnum.BizType bizType) {
        if (bizType == null) {
            return MaterialEnum.BizType.SPU_MATERIAL;
        }
        return bizType == MaterialEnum.BizType.SPU_VIDEO ? MaterialEnum.BizType.SPU_VIDEO : null;
    }

    /**
     * 批量查询商品简要信息
     *
     * @param accountId 当前账号 ID
     * @param spuIds    商品主键
     * @return 商品主键到简要信息, 查不到的商品不在结果中
     */
    private Map<Long, SpuSimpleVO> spuMap(Long accountId, List<Long> spuIds) {
        if (spuIds.isEmpty()) {
            return Map.of();
        }
        return spuInfoApi.listByIds(accountId, spuIds).stream().filter(spu -> spu.getId() != null)
                .collect(Collectors.toMap(SpuSimpleDTO::getId, this::toSpuSimpleVO, (left, right) -> left));
    }

    @Override
    public MaterialCapacityRes capacity(Long accountId) {
        return new MaterialCapacityRes(ordinaryCount(accountId), MaterialProperties.maxCount);
    }

    @Override
    public MaterialSpuStatRes spuStat(Long accountId, MaterialSpuStatQuery query) {
        MaterialSpuStatRes result = new MaterialSpuStatRes();
        int topN = query.getTopN() == null ? 3 : query.getTopN();

        // 1. 先取最近访问的 spuId（头部=最新），去重
        List<Long> cachedIds = cacheApi.listRecentSpuIds(
                accountId, query.getMediaType(), query.getFolderId(), topN);

        List<Long> topIds;
        // countBySpu: spuId -> 该账号下关联的素材数（从 DB 聚合，全缓存时按 bizIds 轻查）
        Map<Long, Integer> countBySpu = new HashMap<>();

        if (cachedIds.size() >= topN) {
            // 缓存已足够，轻量查 count（by bizIds，不限 mediaType/folderId）
            topIds = cachedIds;
            MaterialRelationQuery countQuery = new MaterialRelationQuery();
            countQuery.setBizType(MaterialEnum.BizType.SPU_MATERIAL);
            countQuery.setBizIds(topIds);
            for (MaterialRelationDTO relation : materialRelationRepository.list(countQuery)) {
                if (relation.getBizId() != null) {
                    countBySpu.merge(relation.getBizId(), 1, Integer::sum);
                }
            }
        } else {
            // 2. 缓存不足，DB 聚合补齐（按 materialIds 范围，保持 mediaType/folderId 过滤）
            Set<Long> cachedSet = new HashSet<>(cachedIds);
            MaterialQuery materialQuery = accountQuery(accountId);
            materialQuery.setIsNormal(CommonEnum.YesOrNo.YES);
            materialQuery.setMediaType(query.getMediaType());
            materialQuery.setFolderId(query.getFolderId());
            List<Long> materialIds = repository.list(materialQuery).stream().map(MaterialDTO::getId)
                    .filter(Objects::nonNull).toList();
            if (!materialIds.isEmpty()) {
                MaterialRelationQuery relationQuery = new MaterialRelationQuery();
                relationQuery.setBizType(MaterialEnum.BizType.SPU_MATERIAL);
                relationQuery.setMaterialIds(materialIds);
                Map<Long, Set<Long>> materialsBySpu = new HashMap<>();
                for (MaterialRelationDTO relation : materialRelationRepository.list(relationQuery)) {
                    if (relation.getBizId() != null && relation.getMaterialId() != null) {
                        materialsBySpu.computeIfAbsent(relation.getBizId(), k -> new HashSet<>())
                                .add(relation.getMaterialId());
                    }
                }
                materialsBySpu.forEach((spuId, mats) -> countBySpu.put(spuId, mats.size()));
                // 排除已在缓存中的 spuId，按数量倒序补齐
                List<Long> fallback = materialsBySpu.keySet().stream()
                        .filter(id -> !cachedSet.contains(id))
                        .sorted(Comparator.<Long>comparingInt(id -> materialsBySpu.get(id).size())
                                .reversed().thenComparing(Function.identity()))
                        .limit(topN - cachedIds.size())
                        .toList();
                topIds = new ArrayList<>(cachedIds);
                topIds.addAll(fallback);
            } else {
                topIds = new ArrayList<>(cachedIds);
            }
        }

        if (topIds.isEmpty()) {
            return result;
        }

        Map<Long, SpuSimpleVO> spuMap = spuMap(accountId, topIds);
        Map<Long, Integer> finalCountBySpu = countBySpu;
        result.setTopList(topIds.stream().map(spuId -> {
            MaterialSpuStatRes.Item item = new MaterialSpuStatRes.Item();
            SpuSimpleVO spu = spuMap.get(spuId);
            if (spu == null) {
                spu = new SpuSimpleVO();
                spu.setId(spuId);
            }
            item.setSpu(spu);
            item.setCount(finalCountBySpu.getOrDefault(spuId, 0));
            return item;
        }).toList());
        result.setSpuIdList(topIds);
        return result;
    }

    /**
     * 记录 SPU 访问
     *
     * @param accountId 账号 ID
     * @param mediaType 媒体类型, 可为空
     * @param folderId  文件夹主键, 可为空
     * @param spuIds    本次查询的商品主键列表
     */
    private void recordSpuAccess(Long accountId, MaterialEnum.MediaType mediaType, Long folderId, List<Long> spuIds) {
        if (accountId == null || CollUtil.isEmpty(spuIds)) {
            return;
        }
        cacheApi.recordSpuAccess(accountId, mediaType, folderId, spuIds);
    }

    @Override
    public Page<MaterialBizRes> businessPage(Long accountId, MaterialQuery query) {
        if (query.getBizType() == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "业务类型不能为空");
        }
        Page<MaterialDTO> page = pageByAccount(accountId, query);
        List<MaterialDTO> records = page.getRecords();
        List<Long> materialIds = records.stream().map(MaterialDTO::getId).filter(Objects::nonNull).toList();
        Map<Long, List<MaterialRelationDTO>> relationsByMaterial = new HashMap<>();
        if (query.getBizType() == MaterialEnum.BizType.SPU_VIDEO && !materialIds.isEmpty()) {
            MaterialRelationQuery relationQuery = new MaterialRelationQuery();
            relationQuery.setBizType(MaterialEnum.BizType.SPU_VIDEO);
            relationQuery.setMaterialIds(materialIds);
            for (MaterialRelationDTO relation : materialRelationRepository.list(relationQuery)) {
                if (relation.getMaterialId() != null && relation.getBizId() != null) {
                    relationsByMaterial.computeIfAbsent(relation.getMaterialId(), key -> new ArrayList<>())
                            .add(relation);
                }
            }
        }
        List<Long> spuIds = relationsByMaterial.values().stream().flatMap(List::stream)
                .map(MaterialRelationDTO::getBizId).distinct().toList();
        Map<Long, SpuSimpleDTO> spuMap = spuIds.isEmpty() ? Map.of()
                : spuInfoApi.listByIds(accountId, spuIds).stream()
                .collect(java.util.stream.Collectors.toMap(SpuSimpleDTO::getId, spu -> spu, (left, right) -> left));
        Page<MaterialBizRes> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records.stream().map(material -> {
            MaterialBizRes res = TransferUtils.transfer(toRes(material), MaterialBizRes.class);
            List<MaterialRelationDTO> materialRelations = relationsByMaterial.getOrDefault(material.getId(), List.of());
            List<SpuSimpleVO> spuList = materialRelations.stream()
                    .map(MaterialRelationDTO::getBizId)
                    .map(spuMap::get)
                    .filter(Objects::nonNull)
                    .map(this::toSpuSimpleVO)
                    .toList();
            res.setSpuList(spuList);
            res.setSpu(spuList.isEmpty() ? new SpuSimpleVO() : spuList.getFirst());
            res.setExpandVO(materialRelations.isEmpty() ? new MaterialRelationExpandVO()
                    : materialRelations.getFirst().getExpand());
            return res;
        }).toList());
        return result;
    }

    private SpuSimpleVO toSpuSimpleVO(SpuSimpleDTO spu) {
        SpuSimpleVO result = new SpuSimpleVO();
        result.setId(spu.getId());
        result.setCode(spu.getCode());
        result.setName(spu.getName());
        result.setImg(spu.getImg());
        return result;
    }

    @Override
    public MaterialRes detail(MaterialQuery query) {
        MaterialDTO material = repository.detail(query);
        if (material == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        MaterialRes res = toRes(material);
        if (material.getBizType() != null) {
            MaterialRelationQuery relationQuery = new MaterialRelationQuery();
            relationQuery.setMaterialId(material.getId());
            relationQuery.setBizType(material.getBizType());
            List<MaterialRelationDTO> relations = materialRelationRepository.list(relationQuery);
            res.setBusinessKey(relations.stream().map(MaterialRelationDTO::getBizId).filter(Objects::nonNull)
                    .map(String::valueOf).toList());
            res.setExpandVO(relations.isEmpty() ? new MaterialRelationExpandVO() : relations.getFirst().getExpand());
        }
        return res;
    }

    @Override
    public MaterialRes detail(Long id) {
        MaterialQuery query = new MaterialQuery();
        query.setId(id);
        return detail(query);
    }

    @Override
    public Page<MaterialRes> auditPage(MaterialQuery query) {
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        query.setIsNormal(CommonEnum.YesOrNo.NO);
        query.setMediaType(MaterialEnum.MediaType.VIDEO);
        Page<MaterialDTO> page = repository.page(query);
        Page<MaterialRes> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toRes).toList());
        fillExpandVO(result.getRecords());
        return result;
    }

    private void fillExpandVO(List<MaterialRes> records) {
        List<Long> materialIds = records.stream().filter(item -> item.getBizType() != null)
                .map(MaterialRes::getId).filter(Objects::nonNull).distinct().toList();
        if (materialIds.isEmpty()) {
            return;
        }
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setMaterialIds(materialIds);
        Map<Long, List<MaterialRelationDTO>> relationsByMaterial = materialRelationRepository.list(query)
                .stream().filter(relation -> relation.getMaterialId() != null)
                .collect(Collectors.groupingBy(MaterialRelationDTO::getMaterialId));
        for (MaterialRes res : records) {
            if (res.getBizType() == null) {
                continue;
            }
            List<MaterialRelationDTO> relations = relationsByMaterial.getOrDefault(res.getId(), List.of()).stream()
                    .filter(relation -> relation.getType() == res.getBizType()).toList();
            res.setExpandVO(relations.isEmpty() ? new MaterialRelationExpandVO() : relations.getFirst().getExpand());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void edit(Long accountId, MaterialEditReq req) {
        MaterialDTO material = materialByNo(accountId, req.getMaterialNo());
        if (material == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        String originalName = material.getName();
        String originalDescription = material.getDescription();
        boolean sameUrl = Objects.equals(material.getUrl(), req.getUrl());
        if (!sameUrl && !existingUrls(accountId, material.getBizType(), List.of(req.getUrl())).isEmpty()) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材已存在");
        }
        MaterialFileMeta meta = fileApi.verify(req.getUrl());
        MaterialUploadItemReq item = new MaterialUploadItemReq(req.getUrl(),
                req.getName() == null ? material.getName() : req.getName(),
                req.getDescription() == null ? material.getDescription() : req.getDescription(),
                sameUrl && req.getFormat() == null ? material.getFormat() : req.getFormat(),
                sameUrl && req.getSizeBytes() == null ? material.getSizeBytes() : req.getSizeBytes(),
                sameUrl && req.getWidth() == null ? material.getWidth() : req.getWidth(),
                sameUrl && req.getHeight() == null ? material.getHeight() : req.getHeight(),
                sameUrl && req.getDurationMs() == null ? material.getDurationMs() : req.getDurationMs(),
                sameUrl && req.getCoverUrl() == null ? material.getCoverUrl() : req.getCoverUrl(),
                req.getVideoShowSpuName(),
                req.getScene() == null ? material.getScene() : req.getScene());
        String format = resolveFormat(meta, item);
        long sizeBytes = meta.getSizeBytes() != null ? meta.getSizeBytes()
                : item.getSizeBytes() != null ? item.getSizeBytes() : 0L;

        // 校验素材
        MaterialProperties.validate(material.getMediaType(), format, sizeBytes, item.getDurationMs());

        List<String> displayNames = this.displayNames(accountId);
        displayNames.remove(material.getName());
        material.setName(MaterialProperties.resolveName(item, meta, displayNames));
        material.setDescription(item.getDescription());
        material.setUrl(item.getUrl());
        material.setFormat(format);
        material.setSizeBytes(sizeBytes);
        material.setWidth(item.getWidth());
        material.setHeight(item.getHeight());
        material.setDurationMs(item.getDurationMs());
        material.setCoverUrl(item.getCoverUrl());
        material.setScene(item.getScene());
        if (!sameUrl) {
            resetAuditState(material);
        }
        if (repository.updateContent(material) == 0) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        boolean relationDisplayChanged = updateVideoShowSpuName(material, req.getVideoShowSpuName());
        boolean displayChanged = !Objects.equals(originalName, material.getName())
                || !Objects.equals(originalDescription, material.getDescription()) || relationDisplayChanged;
        if (displayChanged && material.getBizType() == MaterialEnum.BizType.SPU_VIDEO) {
            messageApi.publishEdit(material.getId());
        }
    }

    private boolean updateVideoShowSpuName(MaterialDTO material, String videoShowSpuName) {
        if (videoShowSpuName == null || material.getBizType() != MaterialEnum.BizType.SPU_VIDEO) {
            return false;
        }
        boolean changed = false;
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setMaterialId(material.getId());
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        for (MaterialRelationDTO relation : materialRelationRepository.list(query)) {
            String oldVideoShowSpuName = relation.getExpand() == null ? null
                    : relation.getExpand().getVideoShowSpuName();
            if (Objects.equals(oldVideoShowSpuName, videoShowSpuName)) {
                continue;
            }
            MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
            if (relation.getExpand() != null) {
                expand.setMaterialName(relation.getExpand().getMaterialName());
            }
            expand.setVideoShowSpuName(videoShowSpuName);
            MaterialRelationDTO update = new MaterialRelationDTO();
            update.setExpand(expand);
            MaterialRelationQuery updateQuery = new MaterialRelationQuery();
            updateQuery.setMaterialId(material.getId());
            updateQuery.setBizId(relation.getBizId());
            updateQuery.setBizType(MaterialEnum.BizType.SPU_VIDEO);
            materialRelationRepository.update(updateQuery, update);
            changed = true;
        }
        return changed;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindSpuVideos(Long accountId, String materialNo, List<Long> spuIds) {
        MaterialQuery materialQuery = new MaterialQuery();
        materialQuery.setAccountId(accountId);
        materialQuery.setMaterialNo(materialNo);
        materialQuery.setMediaType(MaterialEnum.MediaType.VIDEO);
        materialQuery.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        MaterialDTO material = repository.detail(materialQuery);

        ThrowsException.isNull(material, "素材");
        Long materialId = material.getId();
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setMaterialId(materialId);
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        query.setBizIds(spuIds);
        List<MaterialRelationDTO> existsDataList = materialRelationRepository.list(query);
        if (CollUtil.isEmpty(existsDataList)) {
            return;
        }
        materialRelationRepository.delete(query);

        for (MaterialRelationDTO data : existsDataList) {
            VideoQuery videoQuery = new VideoQuery();
            videoQuery.setMaterialId(materialId);
            videoQuery.setSpuId(data.getBizId());
            videoQuery.setState(VideoEnum.State.NORMAL);
            videoRepository.updateState(videoQuery, VideoEnum.State.UNBOUND);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long accountId, List<String> materialNos) {
        List<String> distinctNos = materialNos.stream().distinct().toList();
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(accountId);
        query.setMaterialNoList(distinctNos);
        List<MaterialDTO> materials = repository.list(query);
        ThrowsException.isFalse(materials.size() == distinctNos.size(), BaseErrorCode.NODATA, "素材不存在");
        for (MaterialDTO material : materials) {
            MaterialEnum.BizType bizType = material.getBizType();
            boolean spuVideo = bizType == MaterialEnum.BizType.SPU_VIDEO;
            if (bizType != null && (spuVideo || bizType.getCheckSource() == CommonEnum.YesOrNo.YES)
                    && bound(material.getId())) {
                throw new BusinessException(BaseErrorCode.BUSY, "该素材已绑定业务，请先解除绑定");
            }
            if (spuVideo) {
                VideoQuery videoQuery = new VideoQuery();
                videoQuery.setMaterialId(material.getId());
                videoQuery.setState(VideoEnum.State.NORMAL);
                if (videoRepository.count(videoQuery) > 0) {
                    throw new BusinessException(BaseErrorCode.BUSY, "该素材已绑定业务，请先解除绑定");
                }
            }
        }
        // 普通素材不拦截: 连带删除商品引用关系, 商品 video 字段不动
        List<MaterialDTO> ordinary = materials.stream().filter(material -> material.getBizType() == null).toList();
        if (!ordinary.isEmpty()) {
            MaterialRelationQuery relationQuery = new MaterialRelationQuery();
            relationQuery.setBizType(MaterialEnum.BizType.SPU_MATERIAL);
            relationQuery.setMaterialIds(ordinary.stream().map(MaterialDTO::getId).toList());
            materialRelationRepository.delete(relationQuery);
        }
        repository.delete(query);
        Map<Long, Integer> deltas = new HashMap<>();
        ordinary.stream().map(MaterialDTO::getFolderId).filter(Objects::nonNull)
                .forEach(folderId -> deltas.merge(folderId, -1, Integer::sum));
        folderApi.publishCount(accountId, deltas);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void move(Long accountId, List<String> materialNos, Long folderId) {
        List<String> distinctNos = materialNos.stream().distinct().toList();
        MaterialQuery query = accountQuery(accountId);
        query.setMaterialNoList(distinctNos);
        List<MaterialDTO> materials = repository.list(query);
        ThrowsException.isFalse(materials.size() == distinctNos.size(), BaseErrorCode.NODATA, "素材不存在");
        ThrowsException.isTrue(materials.stream().anyMatch(material -> material.getBizType() != null),
                BaseErrorCode.PARAM, "仅普通素材可移动");
        Long targetId = folderApi.resolve(accountId, folderId);
        // 按原文件夹分组条件更新, 计数以实际影响行数为准, 并发移动时不重复计
        Map<Long, List<Long>> idsByFolder = new HashMap<>();
        List<Long> unfiled = new ArrayList<>();
        for (MaterialDTO material : materials) {
            if (Objects.equals(material.getFolderId(), targetId)) {
                continue;
            }
            if (material.getFolderId() == null) {
                unfiled.add(material.getId());
            } else {
                idsByFolder.computeIfAbsent(material.getFolderId(), key -> new ArrayList<>()).add(material.getId());
            }
        }
        Map<Long, Integer> deltas = new HashMap<>();
        idsByFolder.forEach((fromId, ids) -> {
            int moved = repository.moveFolder(accountId, ids, fromId, targetId);
            deltas.merge(fromId, -moved, Integer::sum);
            deltas.merge(targetId, moved, Integer::sum);
        });
        if (!unfiled.isEmpty()) {
            deltas.merge(targetId, repository.moveFolder(accountId, unfiled, null, targetId), Integer::sum);
        }
        folderApi.publishCount(accountId, deltas);
    }

    /**
     * 归一端侧回读格式, 回读为空时退回前端上报格式
     *
     * @param meta 回读结果
     * @param item 上传条目
     * @return 扩展名口径的格式
     */
    private String resolveFormat(MaterialFileMeta meta, MaterialUploadItemReq item) {
        String format = MaterialProperties.normalizeFormat(meta.getFormat());
        return format.isEmpty() ? MaterialProperties.normalizeFormat(item.getFormat()) : format;
    }

    /**
     * 素材持久化数据转查询结果
     *
     * @param material 素材持久化数据
     * @return 素材查询结果
     */
    private MaterialRes toRes(MaterialDTO material) {
        MaterialRes res = TransferUtils.transfer(material, MaterialRes.class);
        res.setUploadTime(material.getCreateTime());
        return res;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appendSpuVideoRelations(Long accountId, Long spuId, List<Long> materialIds) {
        List<Long> ids = materialIds.stream().distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        List<MaterialDTO> materials = validatedSpuVideoMaterials(accountId, ids);
        SpuSimpleVO spuSnapshot = requiredSpuSnapshot(accountId, spuId);
        MaterialRelationQuery relationQuery = spuVideoRelationQuery(spuId);
        List<MaterialRelationDTO> existing = materialRelationRepository.list(relationQuery);
        List<Long> existingIds = existing.stream().map(MaterialRelationDTO::getMaterialId).toList();
        int sort = existing.stream().map(MaterialRelationDTO::getSort).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(-1) + 1;
        Map<Long, String> materialNames = materials.stream()
                .collect(Collectors.toMap(MaterialDTO::getId, MaterialDTO::getName));
        List<MaterialRelationDTO> added = new ArrayList<>();
        for (Long materialId : ids) {
            if (!existingIds.contains(materialId)) {
                added.add(newSpuVideoRelation(spuId, materialId, sort++, materialNames.get(materialId), spuSnapshot));
            }
        }
        materialRelationRepository.insertBatch(added);
        publishRelationsCreated(accountId, added);
        appendSpuMaterialRelations(accountId, spuId, MaterialEnum.MediaType.VIDEO, materials);
    }

    private List<MaterialDTO> validatedSpuVideoMaterials(Long accountId, List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<MaterialDTO> materials = materialsByIds(accountId, ids);
        if (materials.size() != ids.size()) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        if (materials.stream().anyMatch(material -> material.getBizType() != MaterialEnum.BizType.SPU_VIDEO
                || material.getMediaType() != MaterialEnum.MediaType.VIDEO)) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材必须为商品短视频");
        }
        return materials;
    }

    private SpuSimpleVO requiredSpuSnapshot(Long accountId, Long spuId) {
        List<SpuSimpleDTO> spuList = spuInfoApi.listByIds(accountId, List.of(spuId));
        if (spuList.size() != 1 || !Objects.equals(accountId, spuList.get(0).getAccountId())) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
        }
        return toSpuSimpleVO(spuList.get(0));
    }

    private MaterialRelationQuery spuVideoRelationQuery(Long spuId) {
        MaterialRelationQuery relationQuery = new MaterialRelationQuery();
        relationQuery.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        relationQuery.setBizId(spuId);
        relationQuery.addSortField(MaterialRelationQuery.SortField.DEFAULT);
        return relationQuery;
    }

    private MaterialRelationDTO newSpuVideoRelation(Long spuId, Long materialId, int sort, String materialName,
                                                     SpuSimpleVO spuSnapshot) {
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setMaterialId(materialId);
        relation.setBizId(spuId);
        relation.setType(MaterialEnum.BizType.SPU_VIDEO);
        relation.setSort(sort);
        MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
        expand.setMaterialName(materialName);
        expand.setSpuSnapshot(spuSnapshot);
        relation.setExpand(expand);
        return relation;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appendSpuImageRelations(Long accountId, Long spuId, List<Long> materialIds) {
        List<Long> ids = materialIds.stream().distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        List<MaterialDTO> materials = materialsByIds(accountId, ids);
        if (materials.size() != ids.size()) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        if (materials.stream().anyMatch(material -> material.getBizType() != null
                || material.getMediaType() != MaterialEnum.MediaType.IMAGE)) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材必须为普通图片素材");
        }

        List<SpuSimpleDTO> spuList = spuInfoApi.listByIds(accountId, List.of(spuId));
        if (spuList.size() != 1 || !Objects.equals(accountId, spuList.get(0).getAccountId())) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
        }
        SpuSimpleVO spuSnapshot = toSpuSimpleVO(spuList.get(0));
        MaterialRelationQuery relationQuery = new MaterialRelationQuery();
        relationQuery.setBizType(MaterialEnum.BizType.SPU_MATERIAL);
        relationQuery.setBizId(spuId);
        relationQuery.addSortField(MaterialRelationQuery.SortField.DEFAULT);
        List<MaterialRelationDTO> existing = materialRelationRepository.list(relationQuery);
        List<Long> existingIds = existing.stream().map(MaterialRelationDTO::getMaterialId).toList();
        int sort = existing.stream().map(MaterialRelationDTO::getSort).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(-1) + 1;
        Map<Long, String> materialNames = materials.stream()
                .collect(Collectors.toMap(MaterialDTO::getId, MaterialDTO::getName));
        List<MaterialRelationDTO> added = new ArrayList<>();
        for (Long materialId : materialIds.stream().distinct().toList()) {
            if (!existingIds.contains(materialId)) {
                MaterialRelationDTO relation = new MaterialRelationDTO();
                relation.setMaterialId(materialId);
                relation.setBizId(spuId);
                relation.setType(MaterialEnum.BizType.SPU_MATERIAL);
                relation.setSort(sort++);
                MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
                expand.setMaterialName(materialNames.get(materialId));
                expand.setSpuSnapshot(spuSnapshot);
                relation.setExpand(expand);
                added.add(relation);
            }
        }
        materialRelationRepository.insertBatch(added);
        publishRelationsCreated(accountId, added);
        appendSpuMaterialRelations(accountId, spuId, MaterialEnum.MediaType.IMAGE, materials);
    }

    /**
     * 为商品选用的素材库原素材追加商品引用关系
     *
     * <p>商品素材副本与原素材同地址, 按地址与媒体类型回查当前账号的普通素材; 已存在的关系跳过。
     * 引用关系只用于素材库展示与统计, 不发关系新增事件</p>
     *
     * @param accountId 当前账号 ID
     * @param spuId     商品主键
     * @param mediaType 媒体类型, 决定回查普通素材的口径
     * @param materials 本次绑定的商品素材
     */
    private void appendSpuMaterialRelations(Long accountId, Long spuId, MaterialEnum.MediaType mediaType,
                                             List<MaterialDTO> materials) {
        List<String> urls = materials.stream().map(MaterialDTO::getUrl).filter(StrUtil::isNotBlank).distinct().toList();
        if (urls.isEmpty()) {
            return;
        }
        MaterialQuery materialQuery = accountQuery(accountId);
        materialQuery.setIsNormal(CommonEnum.YesOrNo.YES);
        materialQuery.setMediaType(mediaType);
        materialQuery.setUrls(urls);
        List<MaterialDTO> sources = repository.list(materialQuery);
        if (sources.isEmpty()) {
            return;
        }
        MaterialRelationQuery relationQuery = new MaterialRelationQuery();
        relationQuery.setBizType(MaterialEnum.BizType.SPU_MATERIAL);
        relationQuery.setBizId(spuId);
        List<MaterialRelationDTO> existing = materialRelationRepository.list(relationQuery);
        Set<Long> existingIds = existing.stream().map(MaterialRelationDTO::getMaterialId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        int sort = existing.stream().map(MaterialRelationDTO::getSort).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(-1) + 1;
        List<MaterialRelationDTO> added = new ArrayList<>();
        for (MaterialDTO source : sources) {
            if (source.getId() == null || !existingIds.add(source.getId())) {
                continue;
            }
            MaterialRelationDTO relation = new MaterialRelationDTO();
            relation.setMaterialId(source.getId());
            relation.setBizId(spuId);
            relation.setType(MaterialEnum.BizType.SPU_MATERIAL);
            relation.setSort(sort++);
            MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
            expand.setMaterialName(source.getName());
            relation.setExpand(expand);
            added.add(relation);
        }
        if (!added.isEmpty()) {
            materialRelationRepository.insertBatch(added);
        }
    }

    @Override
    public List<Long> businessKeysOfMaterial(Long materialId) {
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setMaterialId(materialId);
        query.addSortField(MaterialRelationQuery.SortField.DEFAULT);
        return materialRelationRepository.list(query).stream()
                .map(MaterialRelationDTO::getBizId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    @Override
    public boolean bound(Long materialId) {
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setMaterialId(materialId);
        return materialRelationRepository.count(query) > 0;
    }

    @Override
    public List<MaterialSpuVideoCountRpcVO> spuVideoCounts(List<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return List.of();
        }
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        query.setBizIds(spuIds);
        return materialRelationRepository.list(query).stream()
                .filter(relation -> relation.getBizId() != null && relation.getMaterialId() != null)
                .collect(Collectors.groupingBy(MaterialRelationDTO::getBizId,
                        Collectors.mapping(MaterialRelationDTO::getMaterialId, Collectors.toSet())))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    MaterialSpuVideoCountRpcVO count = new MaterialSpuVideoCountRpcVO();
                    count.setSpuId(entry.getKey());
                    count.setVideoCount(entry.getValue().size());
                    return count;
                })
                .toList();
    }

    @Override
    public List<MaterialVideoVO> listSpuVideos(Long spuId) {
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        query.setBizId(spuId);
        query.addSortField(MaterialRelationQuery.SortField.DEFAULT);
        List<MaterialRelationDTO> relations = materialRelationRepository.list(query);
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> materialIds = relations.stream()
                .map(MaterialRelationDTO::getMaterialId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, MaterialDTO> materialMap = materialsByIds(null, materialIds).stream()
                .collect(Collectors.toMap(MaterialDTO::getId, Function.identity(), (left, right) -> left));
        return relations.stream()
                .map(relation -> toVideoVO(relation, materialMap.get(relation.getMaterialId())))
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public void addProjectVideos(Long accountId, Long projectId, List<ProjectVideoReq> videos) {
        List<MaterialRelationDTO> relations = buildVideoRelations(accountId, projectId, videos);
        materialRelationRepository.insertBatch(relations);
        publishRelationsCreated(accountId, relations);
    }

    @Override
    public void replaceProjectVideos(Long accountId, Long projectId, List<ProjectVideoReq> videos) {
        if (videos == null) {
            return;
        }
        // 先准备目标素材，全部校验通过后再替换关联
        List<MaterialRelationDTO> relations = buildVideoRelations(accountId, projectId, videos);
        deleteProjectVideos(projectId);
        materialRelationRepository.insertBatch(relations);
        publishRelationsCreated(accountId, relations);
    }

    @Override
    public void deleteProjectVideos(Long projectId) {
        materialRelationRepository.delete(projectVideoQuery(projectId));
    }

    private List<MaterialRelationDTO> buildVideoRelations(Long accountId, Long projectId, List<ProjectVideoReq> videos) {
        if (CollUtil.isEmpty(videos)) {
            return List.of();
        }
        List<MaterialRelationDTO> relations = new ArrayList<>();
        for (ProjectVideoReq item : videos) {
            MaterialVideoVO material = copyOrCreateVideo(accountId,
                    MaterialEnum.BizType.PROJECT_VIDEO, item.getId(), item.getUrl());
            // 不同输入可能复用同一个素材，按素材 ID 保留首次出现的条目
            if (relations.stream().anyMatch(it -> Objects.equals(it.getMaterialId(), material.getId()))) {
                continue;
            }
            // 关联保存提交时的展示名快照，项目视频详情仍读取素材当前名称
            MaterialRelationExpandVO expand = new MaterialRelationExpandVO();
            expand.setMaterialName(item.getName());
            MaterialRelationDTO relation = new MaterialRelationDTO();
            relation.setMaterialId(material.getId());
            relation.setBizId(projectId);
            relation.setType(MaterialEnum.BizType.PROJECT_VIDEO);
            relation.setExpand(expand);
            relation.setSort(relations.size());
            relations.add(relation);
        }
        return relations;
    }

    @Override
    public List<MaterialVideoInfo> listProjectVideos(Long projectId) {
        MaterialRelationQuery query = projectVideoQuery(projectId);
        query.addSortField(MaterialRelationQuery.SortField.DEFAULT);
        List<MaterialRelationDTO> relations = materialRelationRepository.list(query);
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> materialIds = relations.stream().map(MaterialRelationDTO::getMaterialId).distinct().collect(Collectors.toList());
        Map<Long, MaterialDTO> materials = materialsByIds(null, materialIds).stream()
                .collect(Collectors.toMap(MaterialDTO::getId, Function.identity()));
        return relations.stream().filter(relation -> materials.containsKey(relation.getMaterialId()))
                .map(relation -> {
                    MaterialDTO material = materials.get(relation.getMaterialId());
                    MaterialVideoInfo video = TransferUtils.transfer(material, MaterialVideoInfo.class);
                    video.setIndex(relation.getSort());
                    return video;
                }).toList();
    }

    private MaterialRelationQuery projectVideoQuery(Long projectId) {
        MaterialRelationQuery query = new MaterialRelationQuery();
        query.setBizType(MaterialEnum.BizType.PROJECT_VIDEO);
        query.setBizId(projectId);
        return query;
    }

    private MaterialDTO materialByNo(Long accountId, String materialNo) {
        MaterialQuery query = accountQuery(accountId);
        query.setMaterialNo(materialNo);
        return repository.detail(query);
    }

    private List<MaterialDTO> materialsByIds(Long accountId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        MaterialQuery query = accountQuery(accountId);
        query.setIdList(ids);
        return repository.list(query);
    }

    private MaterialDTO materialByUrl(Long accountId, MaterialEnum.BizType bizType, String url) {
        MaterialQuery query = accountQuery(accountId);
        query.setBizType(bizType);
        query.setIsNormal(CommonEnum.YesOrNo.getByBool(bizType == null));
        query.setUrls(List.of(url));
        return repository.detail(query);
    }

    private Page<MaterialDTO> pageByAccount(Long accountId, MaterialQuery query) {
        query.setAccountId(accountId);
        return repository.page(query);
    }

    private int ordinaryCount(Long accountId) {
        MaterialQuery query = accountQuery(accountId);
        query.setIsNormal(CommonEnum.YesOrNo.YES);
        return repository.count(query);
    }

    private List<String> existingUrls(Long accountId, MaterialEnum.BizType bizType, List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return List.of();
        }
        MaterialQuery query = accountQuery(accountId);
        query.setBizType(bizType);
        query.setIsNormal(CommonEnum.YesOrNo.getByBool(bizType == null));
        query.setUrls(urls);
        return repository.list(query).stream().map(MaterialDTO::getUrl).toList();
    }

    private List<String> displayNames(Long accountId) {
        return repository.list(accountQuery(accountId)).stream()
                .map(MaterialDTO::getName).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private MaterialQuery accountQuery(Long accountId) {
        MaterialQuery query = new MaterialQuery();
        query.setAccountId(accountId);
        return query;
    }

    /**
     * 关联与素材组合成跨域视频视图
     *
     * @param relation 关联
     * @param material 素材, 缺失时返回 null
     * @return 视频视图
     */
    private MaterialVideoVO toVideoVO(MaterialRelationDTO relation, MaterialDTO material) {
        MaterialVideoVO video = TransferUtils.transfer(relation, MaterialVideoVO.class);
        TransferUtils.transfer(material, video);
        return video;
    }
}
