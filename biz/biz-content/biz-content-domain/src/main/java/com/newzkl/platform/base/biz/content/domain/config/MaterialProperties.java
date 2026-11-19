package com.newzkl.platform.base.biz.content.domain.config;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.content.model.entity.MaterialFileMeta;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadItemReq;
import com.newzkl.platform.base.biz.content.model.entity.MaterialLimits;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 素材库配置属性
 *
 * <p>前缀 {@code platform.material}, 未在外部配置时取本类默认值</p>
 *
 * @author Reach
 */
@Configuration
@ConfigurationProperties(prefix = "platform.material")
public class MaterialProperties {

    /**
     * 展示名最大长度
     * @ext 与实体列长度一致
     */
    public static final int MAX_NAME_LENGTH = 255;


    /**
     * 单账号素材总条数上限
     * @ext 图片与视频合计计数
     */
    public static Integer maxCount = 500;

    /**
     * 单张图片大小上限(字节)
     */
    public static Long imageMaxBytes = 10L * 1024 * 1024;

    /**
     * 单个视频大小上限(字节)
     */
    public static Long videoMaxBytes = 50L * 1024 * 1024;

    /**
     * 视频时长上限(秒)
     */
    public static Integer videoMaxSeconds = 60;

    /**
     * 单次上传图片条数上限
     */
    public static Integer imageBatchMax = 20;

    /**
     * 单次上传视频条数上限
     */
    public static Integer videoBatchMax = 5;

    /**
     * 允许的视频格式
     */
    public static List<String> videoFormat = List.of("mp4");
    /**
     * 允许的图片格式
     */
    public static List<String> imageFormats = List.of("jpg", "jpeg", "png");

    /**
     * 素材转视频时的默认分类ID
     * @ext 商品视频未指定分类时使用
     */
    public static Long transferVideoDefaultCategoryId = 843878595727621L;

    public void setMaxCount(int maxCount) {
        MaterialProperties.maxCount = maxCount;
    }

    public void setImageMaxBytes(long imageMaxBytes) {
        MaterialProperties.imageMaxBytes = imageMaxBytes;
    }

    public void setVideoMaxBytes(long videoMaxBytes) {
        MaterialProperties.videoMaxBytes = videoMaxBytes;
    }

    public void setVideoMaxSeconds(int videoMaxSeconds) {
        MaterialProperties.videoMaxSeconds = videoMaxSeconds;
    }

    public void setImageBatchMax(int imageBatchMax) {
        MaterialProperties.imageBatchMax = imageBatchMax;
    }

    public void setVideoBatchMax(int videoBatchMax) {
        MaterialProperties.videoBatchMax = videoBatchMax;
    }

    public void setVideoFormat(List<String> videoFormat) {
        MaterialProperties.videoFormat = videoFormat;
    }

    public void setTransferVideoDefaultCategoryId(long transferVideoDefaultCategoryId) {
        MaterialProperties.transferVideoDefaultCategoryId = transferVideoDefaultCategoryId;
    }

    public static int batchMax(MaterialEnum.MediaType mediaType) {
        return mediaType == MaterialEnum.MediaType.VIDEO ? videoBatchMax: imageBatchMax;
    }

    public static void validateCount(MaterialEnum.MediaType mediaType, int singleUploadCount, Supplier<Integer> uploadCountSupplier) {
        int maxUploadCount = batchMax(mediaType);
        if (singleUploadCount > maxUploadCount) {
            throw new BusinessException(BaseErrorCode.PARAM,
                     "{}单次最多上传{}条", mediaType.getValue(), maxUploadCount);
        }
        int count = uploadCountSupplier.get();
        // 业务素材 (bizType 非空) 不占素材库容量限额
        if (count + singleUploadCount > maxCount) {
            throw new BusinessException(BaseErrorCode.BUSY,
                    "素材库最多存储{}条素材，请清理后重试", maxCount);
        }
    }

    public static void validateVideo(String format, Long sizeBytes) {
        if (!CollUtil.contains(videoFormat, format)) {
            throw new BusinessException(BaseErrorCode.PARAM, "视频格式仅支持 {}", videoFormat);
        }
        sizeBytes = sizeBytes == null ? 0L : sizeBytes;
        if (sizeBytes > videoMaxBytes) {
            throw new BusinessException(BaseErrorCode.PARAM, "单个视频不能超过 {}MB", toMega(videoMaxBytes));
        }
    }

    public static void validateVideo(String format, Long sizeBytes, Integer durationMs) {
        validateVideo(format, sizeBytes);
        if (durationMs == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "视频时长缺失，无法校验");
        }
        if (durationMs > videoMaxSeconds * MILLIS_PER_SECOND) {
            throw new BusinessException(BaseErrorCode.PARAM,
                    "视频时长不能超过{}秒", videoMaxSeconds);
        }
    }

    public static void validate(MaterialEnum.MediaType mediaType, String format, Long sizeBytes, Integer durationMs) {
        boolean video = mediaType == MaterialEnum.MediaType.VIDEO;
        if (video) {
            MaterialProperties.validateVideo(format, sizeBytes, durationMs);
        } else {
            MaterialProperties.validateImage(format, sizeBytes);
        }
    }

    /**
     * 校验图片格式与大小
     *
     * @param format    归一的图片格式
     * @param sizeBytes 文件大小
     * @throws BusinessException 格式或大小超限时抛出
     */
    public static void validateImage(String format, Long sizeBytes) {
        if (!CollUtil.contains(imageFormats, format)) {
            throw new BusinessException(BaseErrorCode.PARAM, "图片格式仅支持 {}", imageFormats);
        }
        sizeBytes = sizeBytes == null ? 0L : sizeBytes;
        if (sizeBytes > imageMaxBytes) {
            throw new BusinessException(BaseErrorCode.PARAM,
                    "单张图片不能超过 {}MB", toMega(imageMaxBytes));
        }
    }

    /**
     * 把媒体类型或扩展名归一为小写扩展名
     *
     * @param format 原始格式
     * @return 归一后的格式，空值返回空串
     */
    public static String normalizeFormat(String format) {
        String normalized = StrUtil.nullToEmpty(format).trim().toLowerCase(Locale.ROOT);
        normalized = StrUtil.subSuf(normalized, normalized.lastIndexOf('/') + 1);
        return StrUtil.removePrefix(normalized, ".");
    }

    /**
     * 生成素材展示名, 同账号重名追加后缀
     *
     * @param item         上传条目
     * @param meta         回读结果
     * @param displayNames 账号下已占用的展示名, 命中后写入新名
     * @return 最终展示名
     */
    public static String resolveName(MaterialUploadItemReq item, MaterialFileMeta meta, List<String> displayNames) {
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
        Set<String> displayNameSet = CollUtil.newHashSet(displayNames);
        while (!displayNameSet.add(candidate)) {
            String suffix = "(" + index + ")";
            candidate = base.substring(0, Math.min(base.length(), MAX_NAME_LENGTH - suffix.length())) + suffix;
            index++;
        }
        return candidate;
    }

    /**
     * 取地址末段文件名并去掉最后一段扩展名
     *
     * <p>忽略查询参数和片段，保留点开头的无扩展名文件名</p>
     *
     * @param url 素材地址
     * @return 文件名，取不到返回空串
     */
    public static String fileNameOf(String url) {
        String path = StrUtil.subBefore(StrUtil.nullToEmpty(url), '?', false);
        path = StrUtil.subBefore(path, '#', false);
        String fileName = StrUtil.subSuf(path, path.lastIndexOf('/') + 1);
        return fileName.lastIndexOf('.') > 0 ? StrUtil.subBefore(fileName, '.', true) : fileName;
    }

    /**
     * 秒转毫秒系数
     */
    private static final long MILLIS_PER_SECOND = 1000L;

    /**
     * 字节转兆字节系数
     */
    private static final long BYTES_PER_MEGA = 1024L * 1024L;

    /**
     * 字节换算为兆字节
     *
     * @param bytes 字节数
     * @return 向上取整的兆字节数
     */
    public static long toMega(long bytes) {
        return Math.max(1L, (bytes + BYTES_PER_MEGA - 1) / BYTES_PER_MEGA);
    }


}