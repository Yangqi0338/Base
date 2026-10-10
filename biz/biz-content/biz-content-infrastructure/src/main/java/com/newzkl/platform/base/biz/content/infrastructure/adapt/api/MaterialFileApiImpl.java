package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.model.material.MaterialFileMeta;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import com.qiniu.storage.BucketManager;
import com.qiniu.storage.Configuration;
import com.qiniu.storage.Region;
import com.qiniu.storage.model.FileInfo;
import com.qiniu.util.Auth;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 素材文件回读校验（七牛云）
 *
 * <p>前端直传只提交地址, 本类剥离平台存储域名取对象键后向存储侧回读,
 * 非平台存储域或对象不存在一律拒绝, 避免外链或空链入库</p>
 *
 * <p>区域固定华南(z2), 与平台 bucket 一致; 对象键目录前缀 {@code material/} 由前端直传时遵循,
 * 仅告警不拒绝, 归属校验由存储域前缀承担</p>
 *
 * @author Reach
 */
@Slf4j
@Component
public class MaterialFileApiImpl implements MaterialFileApi {

    /**
     * 素材对象键约定目录前缀
     */
    private static final String KEY_PREFIX = "material/";

    @Override
    public MaterialFileMeta verify(String url) {
        String key = resolveKey(url);
        FileInfo info = stat(key);
        String format = StrUtil.isBlank(info.mimeType) ? FileUtil.extName(key) : info.mimeType;
        return new MaterialFileMeta(key, info.fsize, format);
    }

    /**
     * 剥离平台存储域名取对象键
     *
     * @param url 素材地址
     * @return 对象键
     */
    private String resolveKey(String url) {
        if (StrUtil.isBlank(url)) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材地址不能为空");
        }
        validateConfig();
        String domain = QiniuProperties.domain;
        if (!StrUtil.startWithIgnoreCase(url, domain)) {
            log.warn("素材地址不属于平台存储域 url={}", url);
            throw new BusinessException(BaseErrorCode.PARAM, "素材地址不合法");
        }
        String key = StrUtil.subBefore(url.substring(domain.length()), '?', false);
        key = StrUtil.subBefore(key, '#', false);
        key = StrUtil.removePrefix(key, "/");
        if (StrUtil.isBlank(key)) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材地址不合法");
        }
        if (!key.startsWith(KEY_PREFIX)) {
            log.warn("素材对象键前缀不符合约定, 仍按平台对象登记 key={}", key);
        }
        return key;
    }

    /**
     * 向存储侧回读对象信息
     *
     * @param key 对象键
     * @return 对象信息
     * @throws BusinessException 对象不存在或存储侧不可访问时抛出
     */
    private FileInfo stat(String key) {
        try {
            FileInfo info = bucketManager().stat(QiniuProperties.bucket, key);
            if (info == null) {
                throw new BusinessException(BaseErrorCode.PARAM, "素材文件不存在或不可访问");
            }
            return info;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("素材回读失败 key={}, {}", key, e.getMessage());
            throw new BusinessException(BaseErrorCode.PARAM, "素材文件不存在或不可访问");
        }
    }

    /**
     * 构建存储管理客户端
     *
     * @return 七牛空间管理客户端
     */
    private BucketManager bucketManager() {
        Auth auth = Auth.create(QiniuProperties.accessKey, QiniuProperties.secretKey);
        return new BucketManager(auth, new Configuration(Region.region2()));
    }

    /**
     * 校验存储配置完整性
     *
     * @throws BusinessException 配置缺失时抛出
     */
    private void validateConfig() {
        if (StrUtil.hasBlank(QiniuProperties.accessKey, QiniuProperties.secretKey,
                QiniuProperties.bucket, QiniuProperties.domain)) {
            throw new BusinessException(BaseErrorCode.SERVER, "素材存储配置缺失");
        }
    }
}