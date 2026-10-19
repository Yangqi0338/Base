package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.ObjectMetadata;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.infrastructure.config.AiProductimgOssProperties;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import com.qiniu.common.QiniuException;
import com.qiniu.http.Response;
import com.qiniu.storage.Configuration;
import com.qiniu.storage.Region;
import com.qiniu.storage.UploadManager;
import com.qiniu.util.Auth;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.net.URI;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 图片存储适配
 *
 * <p>供应商图片通过 HTTP 响应流直接上传到平台七牛空间, 密钥/空间/域名复用平台既有的 QiniuProperties;
 * 提交给图像生成供应商前, 把平台图片转存到自有阿里云 OSS, 配置由 AiProductimgOssProperties 承载</p>
 *
 * <p>TODO 待办事项:
 * ① 隐形水印、产出内容复审待接入;
 * ② 上传区域固定华南(z2, up-z2.qiniup.com): 与 bucket zhongzetp 一致, bucket 若迁移需同步调整
 * (亦可改用 Region.autoRegion() 由七牛自动路由, 代价是首次上传多一次区域查询);
 * ③ 既有实现中"文件大于 500K 先压缩"未沿用 —— AI 出图按张计费, 压缩会损失画质,
 * 如确需压缩请明确压缩目标后再开</p>
 *
 * @author Reach
 */
@Slf4j
@Component
public class AiImageStorageApiImpl implements AiImageStorageApi {

    /**
     * 对象键目录前缀
     */
    private static final String KEY_PREFIX = "ai/image";

    /**
     * 提交转存对象键目录前缀
     */
    private static final String SUBMIT_KEY_PREFIX = "ai/submit";

    /**
     * 供应商未带扩展名时的兜底后缀
     */
    private static final String DEFAULT_EXT = "png";

    /**
     * 图片下载连接与读取超时，单位毫秒
     */
    private static final int DOWNLOAD_TIMEOUT_MILLIS = 30_000;

    /**
     * 七牛上传管理器
     * @ext 区域取华南(z2): bucket zhongzetp 属华南, 传错区域七牛会返回 incorrect region
     */
    private final UploadManager uploadManager = new UploadManager(new Configuration(Region.region2()));

    /**
     * 阿里云 OSS 客户端
     * @ext 懒加载后全局复用; 客户端线程安全且内部持有连接池, 关闭由容器销毁时统一处理
     */
    private volatile OSS ossClient;

    @Override
    public List<String> transfer(String taskNo, List<String> providerUrls) {
        validateConfig();
        if (StrUtil.isBlank(taskNo) || !taskNo.matches("[A-Za-z0-9_-]+")
                || providerUrls == null || providerUrls.isEmpty()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "图片转存任务号或图片列表不合法");
        }
        List<String> ossUrls = new ArrayList<>(providerUrls.size());
        for (int index = 0; index < providerUrls.size(); index++) {
            String providerUrl = providerUrls.get(index);
            String ext = extOf(taskNo, index, providerUrl);
            // 对象键按任务号+序号固定, 重复转存覆盖同一对象, 不产生多余文件
            String key = StrUtil.format("{}/{}/{}.{}", KEY_PREFIX, taskNo, index, ext);
            String storedKey = transferStream(taskNo, index, providerUrl, key);
            // 上传响应已校验对象键，访问域名必须与上传空间匹配
            ossUrls.add(accessUrl(storedKey));
        }
        return ossUrls;
    }

    @Override
    public String transferToAliyunOss(String sourceUrl) {
        String endpoint = AiProductimgOssProperties.endpoint;
        String accessKeyId = AiProductimgOssProperties.accessKeyId;
        String accessKeySecret = AiProductimgOssProperties.accessKeySecret;
        String bucket = AiProductimgOssProperties.bucket;
        if (StrUtil.hasBlank(endpoint, accessKeyId, accessKeySecret, bucket)) {
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "阿里云 OSS 配置缺失");
        }
        String ext = extOf("oss-submit", 0, sourceUrl);
        // 对象键按源地址哈希固定, 同源重复转存覆盖同一对象, 不产生多余文件
        String key = StrUtil.format("{}/{}.{}", SUBMIT_KEY_PREFIX, SecureUtil.md5(sourceUrl), ext);
        OSS oss = ossClient();
        try (HttpResponse source = HttpRequest.get(sourceUrl).timeout(DOWNLOAD_TIMEOUT_MILLIS).executeAsync()) {
            if (source.getStatus() != 200) {
                throw new PlatformException(BaseErrorCode.SERVER.getCode(),
                        "平台图片下载失败: HTTP " + source.getStatus());
            }
            try (InputStream body = source.bodyStream()) {
                PushbackInputStream pushback = new PushbackInputStream(body, 16);
                ObjectMetadata metadata = new ObjectMetadata();
                String mime = URLConnection.guessContentTypeFromStream(pushback);
                metadata.setContentType(mime == null ? "application/octet-stream" : mime);
                oss.putObject(bucket, key, pushback, metadata);
            }
            String host = StrUtil.removePrefix(StrUtil.removePrefix(endpoint, "https://"), "http://");
            String url = "https://" + bucket + "." + host + "/" + key;
            log.info("平台图片已转存阿里云 OSS key={} source={}", key, sourceUrl);
            return url;
        } catch (OSSException | ClientException e) {
            log.error("平台图片转存阿里云 OSS 失败 source={}", sourceUrl, e);
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "平台图片转存阿里云 OSS 失败");
        } catch (IOException e) {
            log.error("平台图片转存阿里云 OSS 读取流失败 source={}", sourceUrl, e);
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "平台图片转存阿里云 OSS 失败");
        }
    }

    /**
     * 取阿里云 OSS 客户端
     *
     * <p>客户端线程安全且内部持有连接池, 全局复用避免每次转存重建连接</p>
     *
     * @return OSS 客户端
     */
    private OSS ossClient() {
        OSS client = ossClient;
        if (client == null) {
            synchronized (this) {
                client = ossClient;
                if (client == null) {
                    client = new OSSClientBuilder().build(AiProductimgOssProperties.endpoint,
                            AiProductimgOssProperties.accessKeyId, AiProductimgOssProperties.accessKeySecret);
                    ossClient = client;
                }
            }
        }
        return client;
    }

    /**
     * 容器销毁时关闭阿里云 OSS 客户端
     */
    @PreDestroy
    public void destroy() {
        if (ossClient != null) {
            ossClient.shutdown();
        }
    }

    private void validateConfig() {
        if (StrUtil.hasBlank(QiniuProperties.accessKey, QiniuProperties.secretKey,
                QiniuProperties.bucket, QiniuProperties.domain)) {
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片存储配置缺失");
        }
        try {
            URI domain = URI.create(QiniuProperties.domain);
            if (!("http".equalsIgnoreCase(domain.getScheme()) || "https".equalsIgnoreCase(domain.getScheme()))
                    || domain.getHost() == null
                    || domain.getRawQuery() != null || domain.getRawFragment() != null
                    || domain.getUserInfo() != null
                    || !(StrUtil.isEmpty(domain.getPath()) || "/".equals(domain.getPath()))) {
                throw new IllegalArgumentException("invalid storage domain");
            }
        } catch (IllegalArgumentException e) {
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片存储域名配置不合法");
        }
    }

    /**
     * 取图片扩展名并校验格式
     *
     * @param taskNo      本平台任务号
     * @param index       图片序号
     * @param providerUrl 供应商原始地址
     * @return 小写扩展名
     */
    private String extOf(String taskNo, int index, String providerUrl) {
        if (StrUtil.isBlank(providerUrl)) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "图片地址不能为空");
        }
        String fileName = FileUtil.getName(StrUtil.subBefore(providerUrl, '?', false));
        String ext = FileUtil.extName(fileName).toLowerCase();
        if (StrUtil.isBlank(ext)) {
            // 供应商地址不带扩展名: 兜底为 png, 仅影响对象键后缀, 不影响内容
            log.warn("生图转存图片无扩展名, 兜底为 {} taskNo={} index={}", DEFAULT_EXT, taskNo, index);
            return DEFAULT_EXT;
        }
        if (!CommonUtil.isImage(fileName, false)) {
            log.error("生图转存图片格式不支持 taskNo={} index={} ext={}", taskNo, index, ext);
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "图片格式不支持: " + ext);
        }
        return ext;
    }

    /**
     * 将供应商图片流上传到平台存储
     *
     * @param taskNo      本平台任务号
     * @param index       图片序号
     * @param providerUrl 供应商原始地址
     * @param key         存储对象键
     * @return 实际存储的对象键
     */
    private String transferStream(String taskNo, int index, String providerUrl, String key) {
        try (HttpResponse source = HttpRequest.get(providerUrl).timeout(DOWNLOAD_TIMEOUT_MILLIS).executeAsync()) {
            if (source.getStatus() != 200) {
                throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片下载失败: HTTP " + source.getStatus());
            }
            InputStream body = source.bodyStream();
            if (body == null) {
                throw new PlatformException(BaseErrorCode.SERVER.getCode(), "下载到空内容");
            }
            try (PushbackInputStream content = new PushbackInputStream(body)) {
                int firstByte = content.read();
                if (firstByte < 0) {
                    throw new PlatformException(BaseErrorCode.SERVER.getCode(), "下载到空内容");
                }
                content.unread(firstByte);
                String mime = source.header("Content-Type");
                mime = mime == null ? null : StrUtil.subBefore(mime, ';', false).trim();
                if (!StrUtil.startWithIgnoreCase(mime, "image/")) {
                    mime = URLConnection.guessContentTypeFromName(key);
                }
                return upload(taskNo, index, key, content, mime);
            }
        } catch (PlatformException e) {
            throw e;
        } catch (Exception e) {
            log.warn("生图转存下载失败 taskNo={} index={}, {}", taskNo, index, e.getMessage());
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片下载失败: " + e.getMessage());
        }
    }

    /**
     * 上传图片流到七牛空间
     *
     * @param taskNo 本平台任务号
     * @param index  图片序号
     * @param key    期望对象键
     * @param content 图片内容流
     * @param mime 图片内容类型
     * @return 七牛实际存储的对象键
     */
    private String upload(String taskNo, int index, String key, InputStream content, String mime) {
        String accessKey = QiniuProperties.accessKey;
        String secretKey = QiniuProperties.secretKey;
        String bucket = QiniuProperties.bucket;
        if (StrUtil.hasBlank(accessKey, secretKey, bucket)) {
            log.error("七牛配置缺失, 请检查 qiniuyun.config 下 access-key/secret-key/bucket");
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片存储配置缺失");
        }
        Response response = null;
        try {
            // 指定 bucket:key scope，重试即使内容变化也允许覆盖原对象
            String upToken = Auth.create(accessKey, secretKey).uploadToken(bucket, key);
            response = uploadManager.put(content, key, upToken, null, mime);
            if (!response.isOK()) {
                throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片上传失败: HTTP " + response.statusCode);
            }
            JSONObject json = JSONUtil.parseObj(response.bodyString());
            if (!key.equals(json.getStr("key"))) {
                log.warn("生图转存上传对象键不一致 taskNo={} index={} key={} reqId={}",
                        taskNo, index, key, response.reqId);
                throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片上传响应异常");
            }
            return json.getStr("key");
        } catch (PlatformException e) {
            throw e;
        } catch (QiniuException e) {
            // 七牛拒绝原因(配额/存储空间不足、鉴权失败等)原样带出, 保证错误可追溯
            String detail = errorBody(e);
            if (e.response != null) {
                e.response.close();
            }
            log.error("生图转存上传被拒 taskNo={} index={} key={}, {}", taskNo, index, key, detail);
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片上传失败: " + detail);
        } catch (Exception e) {
            log.error("生图转存上传异常 taskNo={} index={} key={}, {}", taskNo, index, key, e.getMessage());
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "图片上传失败: " + e.getMessage());
        } finally {
            if (response != null) {
                response.close();
            }
        }
    }

    /**
     * 取七牛异常响应体
     *
     * @param e 七牛异常
     * @return 响应体, 取不到时返回异常信息
     */
    private String errorBody(QiniuException e) {
        try {
            return e.response == null ? e.getMessage() : e.response.bodyString();
        } catch (QiniuException ignored) {
            return e.getMessage();
        }
    }

    /**
     * 拼接可访问地址
     *
     * @param key 对象键
     * @return 访问地址
     */
    private String accessUrl(String key) {
        return StrUtil.removeSuffix(QiniuProperties.domain, "/") + "/" + key;
    }
}
