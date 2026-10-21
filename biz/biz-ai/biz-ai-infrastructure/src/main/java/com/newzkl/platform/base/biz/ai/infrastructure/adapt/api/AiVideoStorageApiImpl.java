package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoStorageApi;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoStoredFileDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTransferCommand;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWatermarkProgressDTO;
import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import cn.hutool.core.util.StrUtil;
import com.qiniu.common.QiniuException;
import com.qiniu.processing.OperationManager;
import com.qiniu.processing.OperationStatus;
import com.qiniu.storage.BucketManager;
import com.qiniu.storage.Configuration;
import com.qiniu.storage.Region;
import com.qiniu.storage.UploadManager;
import com.qiniu.storage.model.FileInfo;
import com.qiniu.util.Auth;
import com.qiniu.util.StringMap;
import com.qiniu.util.UrlSafeBase64;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.io.PushbackInputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.TimeUnit;

/**
 * 视频产物转存实现
 *
 * <p>供应商返回的单个视频以边下边传方式转存到平台七牛空间, 不落本地临时文件;
 * 对象键按任务号与序号固定, 重复转存覆盖同一对象</p>
 */
@Component
public class AiVideoStorageApiImpl implements AiVideoStorageApi {
    private static final long MAX_VIDEO_BYTES = 300L * 1024 * 1024;
    private static final String WATERMARK_KEY = "ai/watermark/17920302093193s2mmtno.png";
    private static final String WATERMARK_URL = "https://zztp.zzxyg88.com/ai/watermark/17920302093193s2mmtno.png";
    private static final String WATERMARK_SHA256 = "7ef617368c8fb8029eba980b3551f6754a0798792d0c00f77fade7c9537d2e70";
    /**
     * 七牛处理状态: 成功
     */
    private static final int PERSISTENT_STATUS_SUCCESS = 0;
    /**
     * 七牛处理状态: 等待处理
     */
    private static final int PERSISTENT_STATUS_WAITING = 1;
    /**
     * 七牛处理状态: 正在处理
     */
    private static final int PERSISTENT_STATUS_PROCESSING = 2;
    /**
     * 七牛处理状态: 处理失败
     */
    private static final int PERSISTENT_STATUS_FAILED = 3;
    /**
     * 七牛处理状态: 处理成功但通知提交失败
     */
    private static final int PERSISTENT_STATUS_NOTIFY_FAILED = 4;
    /**
     * MP4 容器头长度
     * @ext 前 4 字节为长度字段, 第 5~8 字节应为 ftyp
     */
    private static final int MP4_HEADER_LENGTH = 12;
    /**
     * 供应商视频源客户端
     * @ext 不跟随重定向(手工逐跳跟随, 最多 4 跳), 关闭连接失败重试;
     * 调用总超时覆盖「读源视频 + 写七牛」全程, 故按大视频的下载+上传耗时留足
     */
    private final OkHttpClient sourceClient = new OkHttpClient.Builder()
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .connectTimeout(15, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(900, TimeUnit.SECONDS).dns(host -> publicAddresses(host))
            .build();

    @Override
    public AiVideoStoredFileDTO transfer(AiVideoTransferCommand command) {
        String key = key(command.getTaskNo(), command.getIndex());
        if (QiniuProperties.accessKey == null || QiniuProperties.secretKey == null
                || QiniuProperties.bucket == null || QiniuProperties.domain == null
                || !QiniuProperties.domain.startsWith("https://")) {
            throw new IllegalStateException("视频存储配置不完整");
        }
        Auth auth = Auth.create(QiniuProperties.accessKey, QiniuProperties.secretKey);
        Configuration configuration = new Configuration(Region.region2());
        BucketManager buckets = new BucketManager(auth, configuration);
        try {
            FileInfo existing = buckets.stat(QiniuProperties.bucket, key);
            if (existing != null && existing.fsize > 0) {
                return stored(key, existing.fsize, existing.hash);
            }
        } catch (com.qiniu.common.QiniuException e) {
            if (e.code() != 612) {
                throw new IllegalStateException("七牛对象核验失败", e);
            }
        }
        UploadManager uploader = new UploadManager(configuration);
        String current = command.getSourceUrl();
        for (int redirect = 0; redirect < 4; redirect++) {
            try (Response response = sourceClient.newCall(new Request.Builder().url(current).get().build()).execute()) {
                if (response.isRedirect()) {
                    String location = response.header("Location");
                    if (location == null) {
                        throw new IllegalStateException("视频源重定向地址缺失");
                    }
                    current = URI.create(current).resolve(location).toString();
                    continue;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    throw new IllegalStateException("视频源暂不可访问");
                }
                long size = response.body().contentLength();
                if (size <= 0) {
                    throw new IllegalStateException("视频源缺少长度信息");
                }
                if (size > MAX_VIDEO_BYTES) {
                    throw new IllegalStateException("视频产物超出存储限制");
                }
                // 边下边传: 源流校验 MP4 容器头后回推, 直接作为上传体, 不落本地临时文件
                try (PushbackInputStream stream = new PushbackInputStream(response.body().byteStream(), MP4_HEADER_LENGTH)) {
                    byte[] header = stream.readNBytes(MP4_HEADER_LENGTH);
                    if (header.length < MP4_HEADER_LENGTH
                            || !"ftyp".equals(new String(header, 4, 4, StandardCharsets.US_ASCII))) {
                        throw new IllegalStateException("视频不是有效MP4容器");
                    }
                    stream.unread(header);
                    com.qiniu.http.Response uploaded = uploader.put(stream, size, key,
                            auth.uploadToken(QiniuProperties.bucket, key), null, "video/mp4", false);
                    try {
                        if (!uploaded.isOK()) {
                            throw new IllegalStateException("视频产物上传失败");
                        }
                        cn.hutool.json.JSONObject result = cn.hutool.json.JSONUtil.parseObj(uploaded.bodyString());
                        if (!key.equals(result.getStr("key"))) {
                            throw new IllegalStateException("视频对象键核验失败");
                        }
                        return stored(key, size, result.getStr("hash"));
                    } finally {
                        uploaded.close();
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("视频产物转存失败", e);
            }
        }
        throw new IllegalStateException("视频源重定向过多");
    }

    @Override
    public String submitWatermark(String taskNo, int index) {
        String originalKey = key(taskNo, index);
        String outputKey = watermarkedKey(taskNo, index);
        Auth auth = auth();
        Configuration configuration = new Configuration(Region.region2());
        BucketManager buckets = new BucketManager(auth, configuration);
        ensureWatermark(buckets, new UploadManager(configuration), auth);
        String operation = "avthumb/mp4/wmImage/" + UrlSafeBase64.encodeToString(
                "kodo://" + QiniuProperties.bucket + "/" + WATERMARK_KEY)
                + "/wmGravity/NorthWest/wmOffsetX/12/wmOffsetY/12|saveas/"
                + UrlSafeBase64.encodeToString(QiniuProperties.bucket + ":" + outputKey);
        try {
            String persistentId = new OperationManager(auth, configuration).pfop(QiniuProperties.bucket, originalKey,
                    operation, new StringMap().put("force", 0));
            if (StrUtil.isBlank(persistentId)) {
                throw new IllegalStateException("七牛水印处理未返回任务号");
            }
            return persistentId;
        } catch (QiniuException e) {
            throw new IllegalStateException("视频水印处理提交失败", e);
        }
    }

    @Override
    public AiVideoWatermarkProgressDTO pollWatermark(String taskNo, int index, String persistentId) {
        String outputKey = watermarkedKey(taskNo, index);
        Auth auth = auth();
        Configuration configuration = new Configuration(Region.region2());
        BucketManager buckets = new BucketManager(auth, configuration);
        AiVideoWatermarkProgressDTO progress = new AiVideoWatermarkProgressDTO();
        if (persistentId == null) {
            AiVideoStoredFileDTO file = existingWatermark(buckets, outputKey);
            if (file != null) {
                progress.setComplete(true);
                progress.setFile(file);
            }
            return progress;
        }
        try {
            OperationStatus status = new OperationManager(auth, configuration).prefop(persistentId);
            if (status.code == PERSISTENT_STATUS_FAILED) {
                progress.setFailed(true);
            } else if (status.code == PERSISTENT_STATUS_SUCCESS
                    || status.code == PERSISTENT_STATUS_NOTIFY_FAILED) {
                // 通知提交失败时处理本身已完成, 但产物是否存在仍需核验
                boolean succeeded = status.items != null && status.items.length == 1
                        && status.items[0].code == 0 && outputKey.equals(status.items[0].key);
                AiVideoStoredFileDTO file = succeeded ? existingWatermark(buckets, outputKey) : null;
                if (file != null) {
                    progress.setComplete(true);
                    progress.setFile(file);
                } else {
                    progress.setFailed(true);
                }
            } else if (status.code != PERSISTENT_STATUS_WAITING && status.code != PERSISTENT_STATUS_PROCESSING) {
                throw new IllegalStateException("七牛水印处理状态未知: " + status.code);
            }
            return progress;
        } catch (QiniuException e) {
            throw new IllegalStateException("七牛水印处理查询失败", e);
        }
    }

    private AiVideoStoredFileDTO existingWatermark(BucketManager buckets, String outputKey) {
        try {
            FileInfo file = buckets.stat(QiniuProperties.bucket, outputKey);
            return file != null && file.fsize > 0 ? stored(outputKey, file.fsize, file.hash) : null;
        } catch (QiniuException e) {
            if (e.code() == 612) {
                return null;
            }
            throw new IllegalStateException("七牛水印对象核验失败", e);
        }
    }

    private Auth auth() {
        if (QiniuProperties.accessKey == null || QiniuProperties.secretKey == null
                || QiniuProperties.bucket == null || QiniuProperties.domain == null
                || !QiniuProperties.domain.startsWith("https://")) {
            throw new IllegalStateException("视频存储配置不完整");
        }
        return Auth.create(QiniuProperties.accessKey, QiniuProperties.secretKey);
    }

    private static String watermarkedKey(String taskNo, int index) {
        String original = key(taskNo, index);
        return original.substring(0, original.length() - "video.mp4".length()) + "watermarked.mp4";
    }

    private void ensureWatermark(BucketManager buckets, UploadManager uploader, Auth auth) {
        try {
            FileInfo existing = buckets.stat(QiniuProperties.bucket, WATERMARK_KEY);
            if (existing != null && existing.fsize > 0) {
                return;
            }
        } catch (QiniuException e) {
            if (e.code() != 612) {
                throw new IllegalStateException("七牛水印素材核验失败", e);
            }
        }
        try (Response response = sourceClient.newCall(new Request.Builder().url(WATERMARK_URL).get().build()).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IllegalStateException("水印素材不可访问");
            }
            byte[] image = response.body().bytes();
            if (image.length != 2251 || !WATERMARK_SHA256.equalsIgnoreCase(sha256(image))) {
                throw new IllegalStateException("水印素材内容校验失败");
            }
            com.qiniu.http.Response uploaded = uploader.put(new ByteArrayInputStream(image), image.length,
                    WATERMARK_KEY, auth.uploadToken(QiniuProperties.bucket, WATERMARK_KEY), null, "image/png", false);
            try {
                if (!uploaded.isOK()) {
                    throw new IllegalStateException("水印素材上传失败");
                }
            } finally {
                uploaded.close();
            }
        } catch (IOException e) {
            throw new IllegalStateException("水印素材转存失败", e);
        }
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    /**
     * 解析固定对象键
     * @param taskNo 平台任务号
     * @param index 产物序号
     * @return 固定对象键
     */
    public static String key(String taskNo, int index) {
        if (taskNo == null || !taskNo.matches("[A-Za-z0-9_-]{1,64}") || index < 0) {
            throw new IllegalArgumentException("视频任务号或产物序号不合法");
        }
        return "ai/video/" + taskNo + "/" + index + "/video.mp4";
    }

    private static List<InetAddress> publicAddresses(String host) throws UnknownHostException {
        List<InetAddress> addresses = Arrays.asList(InetAddress.getAllByName(host));
        for (InetAddress address : addresses) {
            byte[] bytes = address.getAddress();
            if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress() || address.isMulticastAddress()
                    || (bytes.length == 4 && (Byte.toUnsignedInt(bytes[0]) == 0
                    || Byte.toUnsignedInt(bytes[0]) >= 224
                    || (Byte.toUnsignedInt(bytes[0]) == 100 && (Byte.toUnsignedInt(bytes[1]) & 192) == 64)))
                    || (bytes.length == 16 && (Byte.toUnsignedInt(bytes[0]) & 254) == 252)) {
                throw new UnknownHostException("源域名解析到非公网地址");
            }
        }
        return addresses;
    }

    private AiVideoStoredFileDTO stored(String key, long bytes, String hash) {
        AiVideoStoredFileDTO result = new AiVideoStoredFileDTO();
        result.setKey(key);
        result.setUrl(QiniuProperties.domain.replaceAll("/+$", "") + "/" + key);
        result.setSizeBytes(bytes);
        result.setHash(hash);
        return result;
    }
}
