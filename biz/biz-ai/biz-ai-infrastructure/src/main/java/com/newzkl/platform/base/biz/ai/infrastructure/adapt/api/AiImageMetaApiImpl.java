package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageMetaApi;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMeta;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 图片元信息查询端口实现
 *
 * <p>商品图存放于平台七牛空间: 优先在地址后拼 {@code ?imageInfo} 一次取回大小、格式与宽高;
 * 该方式不可用(未开启图片处理/测试域名/非七牛)时退化为 HEAD 只取大小</p>
 *
 * @author Reach
 */
@Slf4j
@Component
public class AiImageMetaApiImpl implements AiImageMetaApi {

    /**
     * 七牛图片信息参数
     */
    private static final String IMAGE_INFO = "imageInfo";

    /**
     * 请求超时, 单位毫秒
     */
    private static final int TIMEOUT_MILLIS = 5_000;

    @Override
    public AiImageMeta query(String imageUrl, boolean followRedirects) {
        if (StrUtil.isBlank(imageUrl)) {
            return null;
        }
        AiImageMeta byImageInfo = queryByImageInfo(imageUrl, followRedirects);
        if (byImageInfo != null) {
            return byImageInfo;
        }
        return queryByHead(imageUrl, followRedirects);
    }

    /**
     * 走七牛图片信息接口取元信息
     *
     * @param imageUrl 图片地址
     * @return 元信息, 不可用时返回 null
     */
    private AiImageMeta queryByImageInfo(String imageUrl, boolean followRedirects) {
        String url = StrUtil.contains(imageUrl, '?') ? imageUrl + "&" + IMAGE_INFO : imageUrl + "?" + IMAGE_INFO;
        try (HttpResponse response = HttpRequest.get(url).timeout(TIMEOUT_MILLIS)
                .setFollowRedirects(followRedirects).execute()) {
            if (response.getStatus() != 200) {
                return null;
            }
            JSONObject json = JSONUtil.parseObj(response.body());
            // 未开启图片处理或私有空间鉴权失败时返回 error 字段
            if (json.containsKey("error")) {
                return null;
            }
            Long size = json.getLong("size");
            Integer width = json.getInt("width");
            Integer height = json.getInt("height");
            if (size == null && width == null) {
                return null;
            }
            return new AiImageMeta(size, json.getStr("format"), width, height);
        } catch (Exception e) {
            log.warn("图片 imageInfo 获取失败 url={}, {}", imageUrl, e.getMessage());
            return null;
        }
    }

    /**
     * 走 HEAD 取 Content-Length
     *
     * @param imageUrl 图片地址
     * @return 仅含大小的元信息, 取不到返回 null
     */
    private AiImageMeta queryByHead(String imageUrl, boolean followRedirects) {
        try (HttpResponse response = HttpRequest.head(imageUrl).timeout(TIMEOUT_MILLIS)
                .setFollowRedirects(followRedirects).execute()) {
            long contentLength = response.contentLength();
            if (contentLength <= 0) {
                return null;
            }
            return new AiImageMeta(contentLength, formatOf(imageUrl), null, null);
        } catch (Exception e) {
            log.warn("图片大小 HEAD 获取失败 url={}, {}", imageUrl, e.getMessage());
            return null;
        }
    }

    /**
     * 从地址推断图片格式
     *
     * @param imageUrl 图片地址
     * @return 小写扩展名, 取不到返回 null
     */
    private static String formatOf(String imageUrl) {
        String name = FileUtil.getName(StrUtil.subBefore(imageUrl, '?', false));
        String ext = FileUtil.extName(name);
        return StrUtil.isBlank(ext) ? null : ext.toLowerCase();
    }
}