package com.newzkl.platform.base.biz.content.domain.material;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.domain.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.entity.*;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.req.ProjectVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadItemReq;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.res.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.res.SpuSimpleVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 素材库管理
 *
 * <p>素材按账号隔离，上传、分页、详情、编辑与删除的读写条件都带账号 ID</p>
 *
 * @author Reach
 */
@Service
@RequiredArgsConstructor
public class MaterialDomain {

    /**
     * 允许的图片格式
     */
    private static final Set<String> IMAGE_FORMATS = Set.of("jpg", "jpeg", "png");

    /**
     * 允许的视频格式
     */
    private static final String VIDEO_FORMAT = "mp4";

    /**
     * 秒转毫秒系数
     */
    private static final long MILLIS_PER_SECOND = 1000L;

    /**
     * 字节转兆字节系数
     */
    private static final long BYTES_PER_MEGA = 1024L * 1024L;

    /**
     * 展示名最大长度
     * @ext 与实体列长度一致
     */
    private static final int MAX_NAME_LENGTH = 255;

    /**
     * AI 视频素材展示名前缀
     */
    private static final String AI_VIDEO_NAME_PREFIX = "AI视频-";

    /**
     * 素材地址已存在时的失败原因
     * @ext 与 {@link #save} 的预检文案保持一致
     */
    private static final String MATERIAL_EXISTS_REASON = "素材已存在";

    private final MaterialRepository repository;
    private final MaterialFileApi fileApi;
    private final MaterialRelationRepository materialRelationRepository;
    private final SpuInfoApi spuInfoApi;
    private final ProjectRepository projectRepository;
    private final MaterialProperties materialProperties;

    /**
     * 准备商品营销短视频素材
     *
     * <p>按业务类型与地址复用素材；商品短视频允许更新地址，其他业务素材保留原记录</p>
     *
     * @param accountId 当前账号 ID
     * @param materialId 选中素材 ID，可空
     * @param url 视频地址，可空；未选素材时必填
     * @return 正确业务类型的短视频素材
     */
    @Transactional(rollbackFor = Exception.class)
    public MaterialVideoVO prepareSpuVideo(Long accountId, Long materialId, String url) {
        MaterialDTO source = null;
        if (materialId != null) {
            List<MaterialDTO> sources = repository.listByIds(accountId, List.of(materialId));
            if (sources.isEmpty()) {
                throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
            }
            source = sources.get(0);
            if (source.getMediaType() != MaterialEnum.MediaType.VIDEO) {
                throw new BusinessException(BaseErrorCode.PARAM, "素材必须为视频");
            }
        }
        boolean suppliedUrl = url != null && !url.isBlank();
        String targetUrl = suppliedUrl ? url : source == null ? null : source.getUrl();
        if (targetUrl == null || targetUrl.isBlank()) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材视频地址不能为空");
        }
        boolean updateSelected = source != null && source.getBizType() == MaterialEnum.BizType.SPU_VIDEO;
        if (updateSelected && Objects.equals(source.getUrl(), targetUrl)) {
            return toVideoVO(source);
        }
        MaterialDTO target = repository.findByUrl(accountId, MaterialEnum.BizType.SPU_VIDEO, targetUrl);
        if (target == null) {
            target = updateSelected ? source : MaterialDTO.builder()
                    .materialNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()))
                    .accountId(accountId).bizType(MaterialEnum.BizType.SPU_VIDEO)
                    .mediaType(MaterialEnum.MediaType.VIDEO)
                    .source(source == null ? MaterialEnum.Source.LOCAL : source.getSource())
                    .sourceBizNo(source == null ? null : source.getSourceBizNo())
                    .name(source == null ? fileNameOf(targetUrl) : source.getName())
                    .format(source == null ? null : source.getFormat())
                    .sizeBytes(source == null ? null : source.getSizeBytes())
                    .width(source == null ? null : source.getWidth())
                    .height(source == null ? null : source.getHeight())
                    .durationMs(source == null ? null : source.getDurationMs())
                    .coverUrl(source == null ? null : source.getCoverUrl()).build();
            if (source == null && target.getName().length() > MAX_NAME_LENGTH) {
                target.setName(target.getName().substring(0, MAX_NAME_LENGTH));
            }
            boolean changedUrl = source == null || !Objects.equals(source.getUrl(), targetUrl);
            if (source == null || suppliedUrl) {
                MaterialFileMeta meta = fileApi.verify(targetUrl);
                String format = normalizeFormat(meta.getFormat());
                if (!VIDEO_FORMAT.equals(format)) {
                    throw new BusinessException(BaseErrorCode.PARAM, "视频格式仅支持 MP4");
                }
                validateVideoSize(meta.getSizeBytes() == null ? 0L : meta.getSizeBytes(),
                        materialProperties.getVideoMaxBytes());
                target.setFormat(format);
                target.setSizeBytes(meta.getSizeBytes());
            }
            target.setUrl(targetUrl);
            if (changedUrl) {
                target.setWidth(null);
                target.setHeight(null);
                target.setDurationMs(null);
                target.setCoverUrl(null);
            }
            try {
                if (updateSelected) {
                    if (repository.updateContent(target) == 0) {
                        throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
                    }
                } else {
                    repository.save(target);
                }
            } catch (DuplicateKeyException e) {
                // 唯一键仲裁并发复制或更新；当前读可见事务快照之后提交的目标素材
                target = repository.findByUrlForUpdate(accountId, MaterialEnum.BizType.SPU_VIDEO, targetUrl);
                if (target == null) {
                    throw e;
                }
            }
        }
        if (target.getMediaType() != MaterialEnum.MediaType.VIDEO) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材必须为视频");
        }
        return toVideoVO(target);
    }

    private MaterialVideoVO toVideoVO(MaterialDTO material) {
        MaterialVideoVO video = new MaterialVideoVO();
        video.setId(material.getId());
        video.setMaterialNo(material.getMaterialNo());
        video.setName(material.getName());
        video.setUrl(material.getUrl());
        video.setCoverUrl(material.getCoverUrl());
        video.setDurationMs(material.getDurationMs());
        return video;
    }

    /**
     * 上传商品短视频素材并绑定多个 SPU
     *
     * <p>媒体类型固定视频、来源固定本地上传、业务类型固定商品短视频;
     * 素材登记成功后按 spuIdList 建立多对多关联</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     * @throws BusinessException 媒体类型非法、容量已满或商品不合法时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public MaterialUploadRes uploadSpuVideo(Long accountId, SpuVideoUploadReq req) {
        MaterialUploadReq uploadReq = new MaterialUploadReq(MaterialEnum.MediaType.VIDEO,
                List.of(req.getItem()), MaterialEnum.BizType.SPU_VIDEO, null);
        uploadReq.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        MaterialUploadRes result = save(accountId, uploadReq, MaterialEnum.Source.LOCAL);
        if (CollUtil.isNotEmpty(result.getMaterials())) {
            Long materialId = result.getMaterials().get(0).getId();
            bindSpuVideos(accountId, materialId, req.getSpuIdList());
        }
        return result;
    }

    /**
     * 上传项目视频素材并绑定项目
     *
     * <p>媒体类型固定视频、来源固定本地上传、业务类型固定项目视频;
     * 素材登记成功后写一条项目视频关联, 顺序追加到项目末尾</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     * @throws BusinessException 项目不存在或媒体校验失败时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public MaterialUploadRes uploadProjectVideo(Long accountId, ProjectVideoUploadReq req) {
        if (!projectRepository.existsProject(req.getProjectId())) {
            throw new BusinessException(BaseErrorCode.NODATA, "项目不存在");
        }
        MaterialUploadReq uploadReq = new MaterialUploadReq(MaterialEnum.MediaType.VIDEO,
                List.of(req.getItem()), MaterialEnum.BizType.PROJECT_VIDEO, null);
        MaterialUploadRes result = save(accountId, uploadReq, MaterialEnum.Source.LOCAL);
        if (CollUtil.isEmpty(result.getMaterials())) {
            String reason = CollUtil.isEmpty(result.getFailures()) ? "视频上传失败"
                    : result.getFailures().get(0).getReason();
            throw new BusinessException(BaseErrorCode.PARAM, reason);
        }
        MaterialRes material = result.getMaterials().get(0);
        int sort = materialRelationRepository
                .listByBiz(MaterialEnum.BizType.PROJECT_VIDEO, req.getProjectId()).size();
        MaterialRelationDTO relation = MaterialRelationDTO.builder()
                .materialId(material.getId())
                .bizId(req.getProjectId())
                .type(MaterialEnum.BizType.PROJECT_VIDEO)
                .name(req.getName() != null ? req.getName() : material.getName())
                .url(material.getUrl())
                .extra(req.getExtra())
                .sort(sort)
                .build();
        materialRelationRepository.insertBatch(List.of(relation));
        return result;
    }

    /**
     * 转存 AI 生成视频为商品短视频素材并关联商品
     *
     * @param accountId  账号 ID
     * @param spuId      关联商品 ID
     * @param taskNo     AI 生成任务号
     * @param url        原片视频地址
     * @param durationMs 视频时长(毫秒)
     */
    @Transactional(rollbackFor = Exception.class)
    public void importAiSpuVideo(Long accountId, Long spuId, String taskNo, String url, Integer durationMs) {
        MaterialUploadReq req = new MaterialUploadReq(MaterialEnum.MediaType.VIDEO,
                List.of(new MaterialUploadItemReq(url, AI_VIDEO_NAME_PREFIX + taskNo, null, null,
                        null, null, durationMs, null)),
                MaterialEnum.BizType.SPU_VIDEO, taskNo);
        MaterialUploadRes result = save(accountId, req, MaterialEnum.Source.AI);
        appendSpuVideoRelations(accountId, spuId, List.of(importMaterialId(accountId, url, result)));
    }

    /**
     * 取导入后的素材主键, 已存在同业务同地址素材时复用
     *
     * @param accountId 账号 ID
     * @param url       原片地址
     * @param result    素材登记结果
     * @return 素材主键
     * @throws BusinessException 登记失败且无法复用已有素材时抛出
     */
    private Long importMaterialId(Long accountId, String url, MaterialUploadRes result) {
        if (CollUtil.isNotEmpty(result.getMaterials())) {
            return result.getMaterials().get(0).getId();
        }
        String reason = CollUtil.isEmpty(result.getFailures()) ? "素材登记失败"
                : result.getFailures().get(0).getReason();
        if (MATERIAL_EXISTS_REASON.equals(reason)) {
            MaterialDTO existing = repository.findByUrl(accountId, MaterialEnum.BizType.SPU_VIDEO, url);
            if (existing != null) {
                return existing.getId();
            }
        }
        throw new BusinessException(BaseErrorCode.PARAM, reason);
    }

    /**
     * 上传素材
     *
     * <p>请求携带来源业务号即按 AI 生成登记, 否则为本地上传, 两条口径共享全部校验、容量与幂等规则</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @return 成功与失败明细
     * @throws BusinessException 媒体类型非法、批量超限或容量已满时抛出
     */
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
        MaterialLimits limits = materialProperties.toLimits();
        int batchMax = batchMax(mediaType, limits);
        if (items.size() > batchMax) {
            throw new BusinessException(BaseErrorCode.PARAM,
                    mediaType.getValue() + "单次最多上传 " + batchMax + " 条");
        }
        // 业务素材 (bizType 非空) 不占素材库容量限额
        if (req.getBizType() == null
                && repository.countOrdinaryByAccount(accountId) + items.size() > limits.getMaxCount()) {
            throw new BusinessException(BaseErrorCode.BUSY,
                    "素材库最多存储 " + limits.getMaxCount() + " 条素材，请清理后重试");
        }
        Set<String> storedUrls = new HashSet<>(repository.existsUrls(accountId, req.getBizType(),
                items.stream().map(MaterialUploadItemReq::getUrl).distinct().toList()));
        Set<String> displayNames = new HashSet<>(repository.listDisplayNames(accountId));
        Set<String> batchUrls = new HashSet<>();
        List<MaterialRes> materials = new ArrayList<>(items.size());
        List<MaterialUploadRes.Failure> failures = new ArrayList<>();
        for (MaterialUploadItemReq item : items) {
            String url = item.getUrl();
            if (!batchUrls.add(url) || storedUrls.contains(url)) {
                failures.add(new MaterialUploadRes.Failure(url, MATERIAL_EXISTS_REASON));
                continue;
            }
            try {
                materials.add(saveOne(accountId, mediaType, item, displayNames, source, sourceBizNo,
                        req.getBizType()));
            } catch (BusinessException e) {
                failures.add(new MaterialUploadRes.Failure(url, e.getMessage()));
            } catch (DuplicateKeyException e) {
                failures.add(new MaterialUploadRes.Failure(url, MATERIAL_EXISTS_REASON));
            }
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

    /**
     * 分页查询素材
     *
     * @param accountId 账号 ID
     * @param query     媒体类型与分页条件
     * @return 素材分页
     */
    public Page<MaterialRes> page(Long accountId, MaterialQuery query) {
        Page<MaterialDTO> page = repository.page(accountId, query);
        Page<MaterialRes> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toRes).toList());
        return result;
    }

    /**
     * 业务素材分页 (素材字段 + 关联商品平展)
     *
     * @param accountId 账号 ID
     * @param query     媒体类型、业务类型与分页条件; bizType 必填
     * @return 业务素材分页
     * @throws BusinessException bizType 为空时抛出
     */
    public Page<MaterialBizRes> businessPage(Long accountId, MaterialQuery query) {
        if (query.getBizType() == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "业务类型不能为空");
        }
        Page<MaterialDTO> page = repository.page(accountId, query);
        List<MaterialDTO> records = page.getRecords();
        List<Long> materialIds = records.stream().map(MaterialDTO::getId).filter(Objects::nonNull).toList();
        Map<Long, Long> firstSpuIdMap = new HashMap<>();
        if (query.getBizType() == MaterialEnum.BizType.SPU_VIDEO && !materialIds.isEmpty()) {
            Map<Long, MaterialRelationDTO> firstRelationMap = new HashMap<>();
            for (MaterialRelationDTO relation : materialRelationRepository
                    .listByMaterialIds(query.getBizType(), materialIds)) {
                if (relation.getMaterialId() == null || relation.getBizId() == null) {
                    continue;
                }
                firstRelationMap.merge(relation.getMaterialId(), relation, (left, right) -> {
                    int leftSort = left.getSort() == null ? Integer.MAX_VALUE : left.getSort();
                    int rightSort = right.getSort() == null ? Integer.MAX_VALUE : right.getSort();
                    return leftSort <= rightSort ? left : right;
                });
            }
            firstRelationMap.forEach((materialId, relation) -> firstSpuIdMap.put(materialId, relation.getBizId()));
        }
        List<Long> spuIds = firstSpuIdMap.values().stream().distinct().toList();
        Map<Long, SpuSimpleDTO> spuMap = spuIds.isEmpty() ? Map.of()
                : spuInfoApi.listByIds(spuIds).stream()
                .collect(java.util.stream.Collectors.toMap(SpuSimpleDTO::getId, spu -> spu, (left, right) -> left));
        Page<MaterialBizRes> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records.stream().map(material -> {
            MaterialBizRes res = TransferUtils.transfer(toRes(material), MaterialBizRes.class);
            SpuSimpleVO spuVO = new SpuSimpleVO();
            SpuSimpleDTO spu = spuMap.get(firstSpuIdMap.get(material.getId()));
            if (spu != null) {
                spuVO.setId(spu.getId());
                spuVO.setCode(spu.getCode());
                spuVO.setName(spu.getName());
                spuVO.setImg(spu.getImg());
            }
            res.setSpu(spuVO);
            return res;
        }).toList());
        return result;
    }

    /**
     * 查询素材详情
     *
     * @param accountId  账号 ID
     * @param materialNo 素材业务号
     * @return 素材详情 (bizType 非空时附带 businessKeyStr)
     * @throws BusinessException 素材不存在或不属于当前账号时抛出
     */
    public MaterialRes detail(Long accountId, String materialNo) {
        MaterialDTO material = repository.findByNo(accountId, materialNo);
        if (material == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        MaterialRes res = toRes(material);
        if (material.getBizType() != null) {
            res.setBusinessKeyStr(businessKeysOfMaterial(material.getId()).stream()
                    .map(String::valueOf)
                    .collect(java.util.stream.Collectors.joining(",")));
        }
        return res;
    }

    /**
     * 编辑素材
     *
     * <p>沿用素材原媒体类型、来源与业务类型, 地址重新回读校验, 商品绑定保持原样</p>
     *
     * @param accountId 账号 ID
     * @param req       素材业务号与编辑内容
     * @throws BusinessException 素材不存在、地址重复或媒体校验失败时抛出
     */
    public void edit(Long accountId, MaterialEditReq req) {
        MaterialDTO material = repository.findByNo(accountId, req.getMaterialNo());
        if (material == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        boolean sameUrl = Objects.equals(material.getUrl(), req.getUrl());
        if (!sameUrl && !repository.existsUrls(accountId, material.getBizType(), List.of(req.getUrl())).isEmpty()) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材已存在");
        }
        MaterialFileMeta meta = fileApi.verify(req.getUrl());
        MaterialUploadItemReq item = new MaterialUploadItemReq(req.getUrl(),
                req.getName() == null ? material.getName() : req.getName(),
                sameUrl && req.getFormat() == null ? material.getFormat() : req.getFormat(),
                sameUrl && req.getSizeBytes() == null ? material.getSizeBytes() : req.getSizeBytes(),
                sameUrl && req.getWidth() == null ? material.getWidth() : req.getWidth(),
                sameUrl && req.getHeight() == null ? material.getHeight() : req.getHeight(),
                sameUrl && req.getDurationMs() == null ? material.getDurationMs() : req.getDurationMs(),
                sameUrl && req.getCoverUrl() == null ? material.getCoverUrl() : req.getCoverUrl());
        String format = resolveFormat(meta, item);
        long sizeBytes = meta.getSizeBytes() != null ? meta.getSizeBytes()
                : item.getSizeBytes() != null ? item.getSizeBytes() : 0L;
        boolean video = material.getMediaType() == MaterialEnum.MediaType.VIDEO;
        if (video) {
            validateVideo(format, sizeBytes, item.getDurationMs());
        } else {
            validateImage(format, sizeBytes);
        }
        Set<String> names = new HashSet<>(repository.listDisplayNames(accountId));
        names.remove(material.getName());
        material.setName(resolveName(item, meta, names));
        material.setUrl(item.getUrl());
        material.setFormat(format);
        material.setSizeBytes(sizeBytes);
        material.setWidth(item.getWidth());
        material.setHeight(item.getHeight());
        material.setDurationMs(video ? item.getDurationMs() : null);
        material.setCoverUrl(video ? item.getCoverUrl() : null);
        try {
            if (repository.updateContent(material) == 0) {
                throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
            }
        } catch (DuplicateKeyException e) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材已存在");
        }
    }

    /**
     * 批量逻辑删除素材
     *
     * <p>整批校验通过后一次性删除, 任一素材不存在或已被业务引用则整批失败</p>
     *
     * @param accountId   账号 ID
     * @param materialNos 素材业务号列表, 重复业务号按一条处理
     * @throws BusinessException 素材不存在或不属于当前账号、已被业务引用时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long accountId, List<String> materialNos) {
        List<String> distinctNos = materialNos.stream().distinct().toList();
        List<MaterialDTO> materials = repository.listByNos(accountId, distinctNos);
        if (materials.size() != distinctNos.size()) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        for (MaterialDTO material : materials) {
            // 已被业务对象引用的素材不允许删除, 避免业务侧留下悬挂素材主键
            MaterialEnum.BizType bizType = material.getBizType();
            if (bizType != null && bizType.getCheckSource() == CommonEnum.YesOrNo.YES
                    && bound(material.getId())) {
                throw new BusinessException(BaseErrorCode.BUSY, "该素材已绑定业务，请先解除绑定");
            }
        }
        if (repository.markDeleted(accountId, distinctNos) != distinctNos.size()) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
    }

    /**
     * 校验并登记单条素材
     *
     * @param accountId    账号 ID
     * @param mediaType    媒体类型
     * @param item         上传条目
     * @param displayNames 账号下已占用的展示名, 命中后追加后缀
     * @param source       素材来源
     * @param sourceBizNo  来源业务号, 本地上传为空
     * @param bizType      素材业务类型, 普通素材为空
     * @return 入库后的素材
     */
    private MaterialRes saveOne(Long accountId, MaterialEnum.MediaType mediaType, MaterialUploadItemReq item,
                                Set<String> displayNames, MaterialEnum.Source source,
                                String sourceBizNo, MaterialEnum.BizType bizType) {
        MaterialFileMeta meta = fileApi.verify(item.getUrl());
        String format = resolveFormat(meta, item);
        long sizeBytes = meta.getSizeBytes() != null ? meta.getSizeBytes()
                : item.getSizeBytes() != null ? item.getSizeBytes() : 0L;
        boolean video = mediaType == MaterialEnum.MediaType.VIDEO;
        if (video) {
            validateVideo(format, sizeBytes, item.getDurationMs());
        } else {
            validateImage(format, sizeBytes);
        }
        MaterialDTO material = MaterialDTO.builder()
                .materialNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()))
                .accountId(accountId)
                .mediaType(mediaType)
                .source(source)
                .bizType(bizType)
                .name(resolveName(item, meta, displayNames))
                .url(item.getUrl())
                .format(format)
                .sizeBytes(sizeBytes)
                .width(item.getWidth())
                .height(item.getHeight())
                .durationMs(video ? item.getDurationMs() : null)
                .coverUrl(video ? item.getCoverUrl() : null)
                .sourceBizNo(sourceBizNo)
                .build();
        repository.save(material);
        return toRes(material);
    }

    /**
     * 校验图片格式与大小
     *
     * @param format    归一的图片格式
     * @param sizeBytes 文件大小
     * @throws BusinessException 格式或大小超限时抛出
     */
    private void validateImage(String format, long sizeBytes) {
        if (!IMAGE_FORMATS.contains(format)) {
            throw new BusinessException(BaseErrorCode.PARAM, "图片格式仅支持 JPG、PNG、JPEG");
        }
        MaterialLimits limits = materialProperties.toLimits();
        if (limits.getImageMaxBytes() != null && sizeBytes > limits.getImageMaxBytes()) {
            throw new BusinessException(BaseErrorCode.PARAM,
                    "单张图片不能超过 " + toMega(limits.getImageMaxBytes()) + "MB");
        }
    }

    /**
     * 校验视频格式、大小与时长
     *
     * @param format     归一的视频格式
     * @param sizeBytes  文件大小
     * @param durationMs 视频时长(毫秒)
     * @throws BusinessException 格式、大小或时长超限时抛出
     */
    private void validateVideo(String format, long sizeBytes, Integer durationMs) {
        if (!VIDEO_FORMAT.equals(format)) {
            throw new BusinessException(BaseErrorCode.PARAM, "视频格式仅支持 MP4");
        }
        MaterialLimits limits = materialProperties.toLimits();
        validateVideoSize(sizeBytes, limits.getVideoMaxBytes());
        if (durationMs == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "视频时长缺失，无法校验");
        }
        if (limits.getVideoMaxSeconds() != null
                && durationMs > limits.getVideoMaxSeconds() * MILLIS_PER_SECOND) {
            throw new BusinessException(BaseErrorCode.PARAM,
                    "视频时长不能超过 " + limits.getVideoMaxSeconds() + " 秒");
        }
    }

    /**
     * 取媒体类型对应的单次上传条数上限
     *
     * @param mediaType 媒体类型
     * @param limits    平台限制参数
     * @return 单次条数上限
     */
    private int batchMax(MaterialEnum.MediaType mediaType, MaterialLimits limits) {
        return mediaType == MaterialEnum.MediaType.VIDEO ? limits.getVideoBatchMax() : limits.getImageBatchMax();
    }

    private void validateVideoSize(long sizeBytes, Long maxBytes) {
        if (maxBytes != null && sizeBytes > maxBytes) {
            throw new BusinessException(BaseErrorCode.PARAM, "单个视频不能超过 " + toMega(maxBytes) + "MB");
        }
    }

    /**
     * 归一端侧回读格式, 回读为空时退回前端上报格式
     *
     * @param meta 回读结果
     * @param item 上传条目
     * @return 扩展名口径的格式
     */
    private String resolveFormat(MaterialFileMeta meta, MaterialUploadItemReq item) {
        String format = normalizeFormat(meta.getFormat());
        return format.isEmpty() ? normalizeFormat(item.getFormat()) : format;
    }

    /**
     * 把媒体类型或扩展名归一为小写扩展名
     *
     * @param format 原始格式
     * @return 归一后的格式
     */
    private String normalizeFormat(String format) {
        if (format == null) {
            return "";
        }
        String normalized = format.trim().toLowerCase(Locale.ROOT);
        int slash = normalized.lastIndexOf('/');
        if (slash >= 0) {
            normalized = normalized.substring(slash + 1);
        }
        return normalized.startsWith(".") ? normalized.substring(1) : normalized;
    }

    /**
     * 生成素材展示名, 同账号重名追加后缀
     *
     * @param item         上传条目
     * @param meta         回读结果
     * @param displayNames 账号下已占用的展示名, 命中后写入新名
     * @return 最终展示名
     */
    private String resolveName(MaterialUploadItemReq item, MaterialFileMeta meta, Set<String> displayNames) {
        String base = item.getName() == null ? "" : item.getName().trim();
        if (base.isEmpty()) {
            base = fileNameOf(item.getUrl());
        }
        if (base.isEmpty()) {
            base = meta.getKey();
        }
        if (base.length() > MAX_NAME_LENGTH) {
            base = base.substring(0, MAX_NAME_LENGTH);
        }
        String candidate = base;
        int index = 1;
        while (!displayNames.add(candidate)) {
            String suffix = "(" + index + ")";
            candidate = base.substring(0, Math.min(base.length(), MAX_NAME_LENGTH - suffix.length())) + suffix;
            index++;
        }
        return candidate;
    }

    /**
     * 取地址末段文件名并去掉扩展名
     *
     * @param url 素材地址
     * @return 文件名, 取不到返回空串
     */
    private String fileNameOf(String url) {
        if (url == null) {
            return "";
        }
        String path = url;
        int query = path.indexOf('?');
        if (query >= 0) {
            path = path.substring(0, query);
        }
        int fragment = path.indexOf('#');
        if (fragment >= 0) {
            path = path.substring(0, fragment);
        }
        int slash = path.lastIndexOf('/');
        String fileName = slash >= 0 ? path.substring(slash + 1) : path;
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    /**
     * 字节换算为兆字节
     *
     * @param bytes 字节数
     * @return 向上取整的兆字节数
     */
    private long toMega(long bytes) {
        return Math.max(1L, (bytes + BYTES_PER_MEGA - 1) / BYTES_PER_MEGA);
    }

    /**
     * 素材持久化数据转查询结果
     *
     * @param material 素材持久化数据
     * @return 素材查询结果
     */
    private MaterialRes toRes(MaterialDTO material) {
        MaterialRes res = new MaterialRes();
        res.setId(material.getId());
        res.setMaterialNo(material.getMaterialNo());
        res.setMediaType(material.getMediaType());
        res.setSource(material.getSource());
        res.setBizType(material.getBizType());
        res.setName(material.getName());
        res.setUrl(material.getUrl());
        res.setFormat(material.getFormat());
        res.setSizeBytes(material.getSizeBytes());
        res.setWidth(material.getWidth());
        res.setHeight(material.getHeight());
        res.setDurationMs(material.getDurationMs());
        res.setCoverUrl(material.getCoverUrl());
        res.setUploadTime(material.getCreateTime());
        return res;
    }

    /**
     * 为商品追加多个短视频关联
     *
     * @param accountId 当前账号 ID
     * @param spuId 商品 ID
     * @param materialIds 已校验的商品短视频 ID，按展示顺序
     */
    @Transactional(rollbackFor = Exception.class)
    public void appendSpuVideoRelations(Long accountId, Long spuId, List<Long> materialIds) {
        List<Long> ids = materialIds.stream().distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        List<MaterialDTO> materials = repository.listByIdsForUpdate(accountId, ids);
        if (materials.size() != ids.size()) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        if (materials.stream().anyMatch(material -> material.getBizType() != MaterialEnum.BizType.SPU_VIDEO
                || material.getMediaType() != MaterialEnum.MediaType.VIDEO)) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材必须为商品短视频");
        }

        List<SpuSimpleDTO> spuList = spuInfoApi.listByIds(List.of(spuId));
        if (spuList.size() != 1 || !Objects.equals(accountId, spuList.get(0).getAccountId())) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
        }
        List<MaterialRelationDTO> existing = materialRelationRepository.listByBiz(MaterialEnum.BizType.SPU_VIDEO, spuId);
        List<Long> existingIds = existing.stream().map(MaterialRelationDTO::getMaterialId).toList();
        int sort = existing.stream().map(MaterialRelationDTO::getSort).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(-1) + 1;
        List<MaterialRelationDTO> added = new ArrayList<>();
        for (Long materialId : materialIds.stream().distinct().toList()) {
            if (!existingIds.contains(materialId)) {
                added.add(MaterialRelationDTO.builder().materialId(materialId).bizId(spuId)
                        .type(MaterialEnum.BizType.SPU_VIDEO).sort(sort++).build());
            }
        }
        materialRelationRepository.insertBatch(added);
    }

    /**
     * 为素材绑定多个 SPU
     *
     * <p>先清空该素材已有商品短视频关联, 再按入参顺序重建</p>
     *
     * @param accountId  账号 ID
     * @param materialId 素材主键
     * @param spuIdList  SPU 主键列表
     * @throws BusinessException SPU 不存在或不属于当前账号时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public void bindSpuVideos(Long accountId, Long materialId, List<Long> spuIdList) {
        if (materialId == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材主键不能为空");
        }
        List<Long> idList = spuIdList == null ? List.of()
                : spuIdList.stream().filter(Objects::nonNull).distinct().toList();
        if (idList.isEmpty()) {
            throw new BusinessException(BaseErrorCode.PARAM, "关联商品不能为空");
        }
        List<SpuSimpleDTO> spuList = spuInfoApi.listByIds(idList);
        if (CollUtil.size(spuList) != idList.size()) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品不存在");
        }
        Map<Long, SpuSimpleDTO> spuMap = spuList.stream()
                .collect(Collectors.toMap(SpuSimpleDTO::getId, Function.identity(), (left, right) -> left));
        List<MaterialRelationDTO> relations = new ArrayList<>(idList.size());
        for (int index = 0; index < idList.size(); index++) {
            Long spuId = idList.get(index);
            SpuSimpleDTO spu = spuMap.get(spuId);
            if (spu == null || !Objects.equals(accountId, spu.getAccountId())) {
                throw new BusinessException(BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
            }
            relations.add(MaterialRelationDTO.builder()
                    .materialId(materialId)
                    .bizId(spuId)
                    .type(MaterialEnum.BizType.SPU_VIDEO)
                    .sort(index)
                    .build());
        }
        materialRelationRepository.deleteByMaterialId(materialId);
        materialRelationRepository.insertBatch(relations);
    }

    /**
     * 查素材关联的业务主键列表
     *
     * @param materialId 素材主键
     * @return 业务主键列表, 按关联顺序
     */
    public List<Long> businessKeysOfMaterial(Long materialId) {
        return materialRelationRepository.listByMaterialId(materialId).stream()
                .map(MaterialRelationDTO::getBizId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 判断素材是否仍被任一业务对象引用
     *
     * @param materialId 素材主键
     * @return 被引用返回 true
     */
    public boolean bound(Long materialId) {
        return materialRelationRepository.countByMaterialId(materialId) > 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public List<MaterialVideoVO> listSpuVideos(Long spuId) {
        List<MaterialRelationDTO> relations = materialRelationRepository
                .listByBiz(MaterialEnum.BizType.SPU_VIDEO, spuId);
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> materialIds = relations.stream()
                .map(MaterialRelationDTO::getMaterialId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, MaterialDTO> materialMap = repository.listByIds(materialIds).stream()
                .collect(Collectors.toMap(MaterialDTO::getId, Function.identity(), (left, right) -> left));
        return relations.stream()
                .map(relation -> toVideoVO(relation, materialMap.get(relation.getMaterialId())))
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 关联与素材组合成跨域视频视图
     *
     * @param relation 关联
     * @param material 素材, 缺失时返回 null
     * @return 视频视图
     */
    private MaterialVideoVO toVideoVO(MaterialRelationDTO relation, MaterialDTO material) {
        if (material == null) {
            return null;
        }
        MaterialVideoVO video = new MaterialVideoVO();
        video.setId(material.getId());
        video.setMaterialNo(material.getMaterialNo());
        video.setName(material.getName());
        video.setUrl(material.getUrl());
        video.setCoverUrl(material.getCoverUrl());
        video.setDurationMs(material.getDurationMs());
        video.setSort(relation.getSort());
        return video;
    }
}
