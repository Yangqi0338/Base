package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoStorageApi;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoStoredFileDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTransferCommand;
import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import com.qiniu.storage.*;
import com.qiniu.storage.model.FileInfo;
import com.qiniu.util.Auth;
import okhttp3.*;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 视频产物转存实现
 */
@Component
public class AiVideoStorageApiImpl implements AiVideoStorageApi {
    private static final long MAX_VIDEO_BYTES = 300L * 1024 * 1024;
    private final OkHttpClient sourceClient = new OkHttpClient.Builder()
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .connectTimeout(15, TimeUnit.SECONDS).readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(300, TimeUnit.SECONDS).dns(host -> publicAddresses(host))
            .build();

    @Override
    public AiVideoStoredFileDTO transfer(AiVideoTransferCommand command) {
        String key = key(command.getTaskNo(), command.getIndex(), command.isCover());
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
        Path temporary = null;
        try {
            temporary = Files.createTempFile("ai-video-", ".part");
            download(command.getSourceUrl(), temporary, command.isCover());
            if (command.isCover()) {
                BufferedImage image = ImageIO.read(temporary.toFile());
                if (image == null) {
                    throw new IllegalStateException("封面不是有效图片");
                }
                if (!ImageIO.write(image, "jpg", temporary.toFile())) {
                    throw new IllegalStateException("封面编码失败");
                }
            } else {
                try (InputStream content = Files.newInputStream(temporary)) {
                    byte[] header = content.readNBytes(12);
                    if (header.length < 12 || !"ftyp".equals(new String(header, 4, 4, java.nio.charset.StandardCharsets.US_ASCII))) {
                        throw new IllegalStateException("视频不是有效MP4容器");
                    }
                }
            }
            UploadManager uploader = new UploadManager(configuration);
            com.qiniu.http.Response response = uploader.put(temporary.toFile(), key,
                    auth.uploadToken(QiniuProperties.bucket, key));
            try {
                if (!response.isOK()) {
                    throw new IllegalStateException("视频产物上传失败");
                }
                cn.hutool.json.JSONObject result = cn.hutool.json.JSONUtil.parseObj(response.bodyString());
                if (!key.equals(result.getStr("key"))) {
                    throw new IllegalStateException("视频对象键核验失败");
                }
                return stored(key, Files.size(temporary), result.getStr("hash"));
            } finally {
                response.close();
            }
        } catch (IOException e) {
            throw new IllegalStateException("视频产物转存失败", e);
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
            }
        }
    }

    /**
     * 解析固定对象键
     * @param taskNo 平台任务号
     * @param index 产物序号
     * @param cover 是否封面
     * @return 固定对象键
     */
    public static String key(String taskNo, int index, boolean cover) {
        if (taskNo == null || !taskNo.matches("[A-Za-z0-9_-]{1,64}") || index < 0) {
            throw new IllegalArgumentException("视频任务号或产物序号不合法");
        }
        return "ai/video/" + taskNo + "/" + index + "/" + (cover ? "cover.jpg" : "video.mp4");
    }

    /**
     * 校验供应商源地址
     * @param sourceUrl 原始地址
     */
    public static void validateSource(String sourceUrl) {
        URI uri = URI.create(sourceUrl);
        String host = uri.getHost();
        if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || uri.getUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || !(host.equals("cloud.video.taobao.com") || host.endsWith(".alicdn.com"))) {
            throw new IllegalArgumentException("非允许的视频源地址");
        }
    }

    private void download(String sourceUrl, Path target, boolean cover) throws IOException {
        String current = sourceUrl;
        for (int redirect = 0; redirect < 4; redirect++) {
            validateSource(current);
            try (Response response = sourceClient.newCall(new Request.Builder().url(current).get().build()).execute()) {
                if (response.isRedirect()) {
                    String location = response.header("Location");
                    if (location == null) { throw new IOException("缺失重定向地址"); }
                    current = URI.create(current).resolve(location).toString();
                    continue;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    throw new IOException("视频源暂不可访问");
                }
                long maximum = cover ? 15L * 1024 * 1024 : MAX_VIDEO_BYTES;
                long bytes = 0;
                try (InputStream input = response.body().byteStream(); OutputStream output = Files.newOutputStream(target)) {
                    byte[] buffer = new byte[64 * 1024];
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        bytes += count;
                        if (bytes > maximum) { throw new IOException("视频产物超出存储限制"); }
                        output.write(buffer, 0, count);
                    }
                }
                if (bytes == 0) { throw new IOException("空视频产物"); }
                return;
            }
        }
        throw new IOException("源地址重定向过多");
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
