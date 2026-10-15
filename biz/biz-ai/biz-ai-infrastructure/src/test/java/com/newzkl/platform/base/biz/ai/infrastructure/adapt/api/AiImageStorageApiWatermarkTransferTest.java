//package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;
//
//import cn.hutool.core.io.FileUtil;
//import cn.hutool.core.util.StrUtil;
//import cn.hutool.http.HttpUtil;
//import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
//import com.qiniu.http.Response;
//import com.qiniu.storage.Configuration;
//import com.qiniu.storage.Region;
//import com.qiniu.storage.UploadManager;
//import com.qiniu.util.Auth;
//import org.junit.jupiter.api.Test;
//
//import java.io.ByteArrayInputStream;
//
///**
// * 图片转存水印目录集成测试
// *
// * <p>真实下载指定图片并真实上传到平台七牛空间的 {@code ai/watermark} 目录下, 只做功能不做校验</p>
// *
// * @author Reach
// */
//class AiImageStorageApiWatermarkTransferTest {
//
//    /**
//     * 待转存的源图片地址
//     */
//    private static final String SOURCE_IMAGE_URL =
//            "https://zztp.zzxyg88.com/aiTaiwan/17920302093193s2mmtno.png";
//
//    @Test
//    void transferToWatermarkDir() throws Exception {
//        byte[] content = HttpUtil.downloadBytes(SOURCE_IMAGE_URL);
//        String key = "ai/watermark/" + FileUtil.getName(StrUtil.subBefore(SOURCE_IMAGE_URL, '?', false));
//
//        UploadManager uploadManager = new UploadManager(new Configuration(Region.region2()));
//        String upToken = Auth.create(QiniuProperties.accessKey, QiniuProperties.secretKey)
//                .uploadToken(QiniuProperties.bucket, key);
//        Response response = null;
//        try {
//            response = uploadManager.put(new ByteArrayInputStream(content), key, upToken, null, "image/png");
//            System.out.println("[转存] 上传响应: " + response.bodyString());
//        } finally {
//            if (response != null) {
//                response.close();
//            }
//        }
//        System.out.println("[转存] 地址: " + StrUtil.removeSuffix(QiniuProperties.domain, "/") + "/" + key);
//    }
//}
