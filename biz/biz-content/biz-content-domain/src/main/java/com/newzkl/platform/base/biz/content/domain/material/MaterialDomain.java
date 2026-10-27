package com.newzkl.platform.base.biz.content.domain.material;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.model.material.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.material.MaterialBizType;
import com.newzkl.platform.base.biz.content.model.material.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialFileMeta;
import com.newzkl.platform.base.biz.content.model.material.MaterialLimits;
import com.newzkl.platform.base.biz.content.model.material.MaterialMediaType;
import com.newzkl.platform.base.biz.content.model.material.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.material.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialRes;
import com.newzkl.platform.base.biz.content.model.material.MaterialSource;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadItemReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.material.SpuSimpleDTO;
import com.newzkl.platform.base.biz.content.model.material.SpuSimpleVO;
import com.newzkl.platform.base.biz.content.model.material.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.project.req.ProjectVideoUploadReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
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

    private final MaterialRepository repository;
    private final MaterialFileApi fileApi;
    private final MaterialRelationDomain materialRelationDomain;
    private final MaterialRelationRepository materialRelationRepository;
    private final SpuInfoApi spuInfoApi;
    private final ProjectRepository projectRepository;

    /**
     * 上传商品短视频素材并绑定多个 SPU
     *
     * <p>媒体类型固定视频、来源固定本地上传、业务类型固定商品短视频;
     * 素材登记成功后按 spuIdList 建立多对多关联</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @param limits    平台限制参数
     * @return 成功与失败明细
     * @throws BusinessException 媒体类型非法、容量已满或商品不合法时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public MaterialUploadRes uploadSpuVideo(Long accountId, SpuVideoUploadReq req, MaterialLimits limits) {
        MaterialUploadReq uploadReq = new MaterialUploadReq(MaterialMediaType.VIDEO,
                List.of(req.getItem()), MaterialBizType.SPU_VIDEO, null);
        uploadReq.setBizType(MaterialBizType.SPU_VIDEO);
        MaterialUploadRes result = save(accountId, uploadReq, limits, MaterialSource.LOCAL);
        if (CollUtil.isNotEmpty(result.getMaterials())) {
            Long materialId = result.getMaterials().get(0).getId();
            materialRelationDomain.bindSpuVideos(accountId, materialId, req.getSpuIdList());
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
     * @param limits    平台限制参数
     * @return 成功与失败明细
     * @throws BusinessException 项目不存在或媒体校验失败时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public MaterialUploadRes uploadProjectVideo(Long accountId, ProjectVideoUploadReq req, MaterialLimits limits) {
        if (!projectRepository.existsProject(req.getProjectId())) {
            throw new BusinessException(BaseErrorCode.NODATA, "项目不存在");
        }
        MaterialUploadReq uploadReq = new MaterialUploadReq(MaterialMediaType.VIDEO,
                List.of(req.getItem()), MaterialBizType.PROJECT_VIDEO, null);
        MaterialUploadRes result = save(accountId, uploadReq, limits, MaterialSource.LOCAL);
        if (CollUtil.isEmpty(result.getMaterials())) {
            String reason = CollUtil.isEmpty(result.getFailures()) ? "视频上传失败"
                    : result.getFailures().get(0).getReason();
            throw new BusinessException(BaseErrorCode.PARAM, reason);
        }
        MaterialRes material = result.getMaterials().get(0);
        int sort = materialRelationRepository
                .listByBiz(MaterialBizType.PROJECT_VIDEO, req.getProjectId()).size();
        MaterialRelationDTO relation = MaterialRelationDTO.builder()
                .materialId(material.getId())
                .bizId(req.getProjectId())
                .type(MaterialBizType.PROJECT_VIDEO)
                .name(req.getName() != null ? req.getName() : material.getName())
                .url(material.getUrl())
                .extra(req.getExtra())
                .sort(sort)
                .build();
        materialRelationRepository.insertBatch(List.of(relation));
        return result;
    }

    /**
     * 上传素材
     *
     * <p>请求携带来源业务号即按 AI 生成登记, 否则为本地上传, 两条口径共享全部校验、容量与幂等规则</p>
     *
     * @param accountId 账号 ID
     * @param req       上传请求
     * @param limits    平台限制参数
     * @return 成功与失败明细
     * @throws BusinessException 媒体类型非法、批量超限或容量已满时抛出
     */
    public MaterialUploadRes upload(Long accountId, MaterialUploadReq req, MaterialLimits limits) {
        return save(accountId, req, limits, resolveSource(req));
    }

    /**
     * 登记素材, 来源由调用方指定
     *
     * <p>批量与容量超限整批拒绝; 单条校验失败只影响该条, 其余继续入库</p>
     *
     * @param accountId 账号 ID
     * @param req       登记请求
     * @param limits    平台限制参数
     * @param source    素材来源
     * @return 成功与失败明细
     * @throws BusinessException 媒体类型非法、批量超限或容量已满时抛出
     */
    private MaterialUploadRes save(Long accountId, MaterialUploadReq req, MaterialLimits limits,
                                   MaterialSource source) {
        MaterialMediaType mediaType = req.getMediaType();
        List<MaterialUploadItemReq> items = req.getItems();
        String sourceBizNo = source == MaterialSource.AI ? req.getSourceBizNo() : null;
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
        Set<String> storedUrls = new HashSet<>(repository.existsUrls(accountId,
                items.stream().map(MaterialUploadItemReq::getUrl).distinct().toList()));
        Set<String> displayNames = new HashSet<>(repository.listDisplayNames(accountId));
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
                materials.add(saveOne(accountId, mediaType, item, limits, displayNames, source, sourceBizNo,
                        req.getBizType()));
            } catch (BusinessException e) {
                failures.add(new MaterialUploadRes.Failure(url, e.getMessage()));
            } catch (DuplicateKeyException e) {
                failures.add(new MaterialUploadRes.Failure(url, "素材已存在"));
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
    private MaterialSource resolveSource(MaterialUploadReq req) {
        String sourceBizNo = req.getSourceBizNo();
        return sourceBizNo == null || sourceBizNo.isBlank() ? MaterialSource.LOCAL : MaterialSource.AI;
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
        if (query.getBizType() == MaterialBizType.SPU_VIDEO && !materialIds.isEmpty()) {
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
            res.setBusinessKeyStr(materialRelationDomain.businessKeysOfMaterial(material.getId()).stream()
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
     * @param limits    平台限制参数
     * @throws BusinessException 素材不存在、地址重复或媒体校验失败时抛出
     */
    public void edit(Long accountId, MaterialEditReq req, MaterialLimits limits) {
        MaterialDTO material = repository.findByNo(accountId, req.getMaterialNo());
        if (material == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        boolean sameUrl = Objects.equals(material.getUrl(), req.getUrl());
        if (!sameUrl && !repository.existsUrls(accountId, List.of(req.getUrl())).isEmpty()) {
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
        boolean video = material.getMediaType() == MaterialMediaType.VIDEO;
        if (video) {
            validateVideo(format, sizeBytes, item.getDurationMs(), limits);
        } else {
            validateImage(format, sizeBytes, limits);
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
     * 逻辑删除素材
     *
     * @param accountId  账号 ID
     * @param materialNo 素材业务号
     * @throws BusinessException 素材不存在或不属于当前账号时抛出
     */
    public void delete(Long accountId, String materialNo) {
        MaterialDTO material = repository.findByNo(accountId, materialNo);
        if (material == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
        // 已被业务对象引用的素材不允许删除, 避免业务侧留下悬挂素材主键
        MaterialBizType bizType = material.getBizType();
        if (bizType != null && bizType.getCheckSource() == CommonEnum.YesOrNo.YES && materialRelationDomain.bound(material.getId())) {
            throw new BusinessException(BaseErrorCode.BUSY, "该素材已绑定业务，请先解除绑定");
        }
        if (repository.markDeleted(accountId, materialNo) == 0) {
            throw new BusinessException(BaseErrorCode.NODATA, "素材不存在");
        }
    }

    /**
     * 校验并登记单条素材
     *
     * @param accountId    账号 ID
     * @param mediaType    媒体类型
     * @param item         上传条目
     * @param limits       平台限制参数
     * @param displayNames 账号下已占用的展示名, 命中后追加后缀
     * @param source       素材来源
     * @param sourceBizNo  来源业务号, 本地上传为空
     * @param bizType      素材业务类型, 普通素材为空
     * @return 入库后的素材
     */
    private MaterialRes saveOne(Long accountId, MaterialMediaType mediaType, MaterialUploadItemReq item,
                                MaterialLimits limits, Set<String> displayNames, MaterialSource source,
                                String sourceBizNo, MaterialBizType bizType) {
        MaterialFileMeta meta = fileApi.verify(item.getUrl());
        String format = resolveFormat(meta, item);
        long sizeBytes = meta.getSizeBytes() != null ? meta.getSizeBytes()
                : item.getSizeBytes() != null ? item.getSizeBytes() : 0L;
        boolean video = mediaType == MaterialMediaType.VIDEO;
        if (video) {
            validateVideo(format, sizeBytes, item.getDurationMs(), limits);
        } else {
            validateImage(format, sizeBytes, limits);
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
     * @param limits    平台限制参数
     * @throws BusinessException 格式或大小超限时抛出
     */
    private void validateImage(String format, long sizeBytes, MaterialLimits limits) {
        if (!IMAGE_FORMATS.contains(format)) {
            throw new BusinessException(BaseErrorCode.PARAM, "图片格式仅支持 JPG、PNG、JPEG");
        }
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
     * @param limits     平台限制参数
     * @throws BusinessException 格式、大小或时长超限时抛出
     */
    private void validateVideo(String format, long sizeBytes, Integer durationMs, MaterialLimits limits) {
        if (!VIDEO_FORMAT.equals(format)) {
            throw new BusinessException(BaseErrorCode.PARAM, "视频格式仅支持 MP4");
        }
        if (limits.getVideoMaxBytes() != null && sizeBytes > limits.getVideoMaxBytes()) {
            throw new BusinessException(BaseErrorCode.PARAM,
                    "单个视频不能超过 " + toMega(limits.getVideoMaxBytes()) + "MB");
        }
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
    private int batchMax(MaterialMediaType mediaType, MaterialLimits limits) {
        return mediaType == MaterialMediaType.VIDEO ? limits.getVideoBatchMax() : limits.getImageBatchMax();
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
}
