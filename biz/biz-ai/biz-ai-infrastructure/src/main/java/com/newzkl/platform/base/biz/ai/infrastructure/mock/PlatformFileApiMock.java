package com.newzkl.platform.base.biz.ai.infrastructure.mock;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.PlatformFileApi;
import com.newzkl.platform.base.biz.ai.model.storage.PlatformFileMeta;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 平台存储文件回读端口临时联调桩
 *
 * <p>TODO 临时联调代码, 联调完成后删除; 开启 {@code platform.ai.video.mock-enabled=true} 后
 * 替代素材库回读: 任意首帧图地址固定返回合规文件信息, 不访问 content 域</p>
 */
@Component
@Primary
@ConditionalOnProperty(prefix = "platform.ai.video", name = "mock-enabled", havingValue = "true")
public class PlatformFileApiMock implements PlatformFileApi {

    /**
     * 预置图片大小(字节)
     *
     * <p>低于常见首帧图上限, 保证大小校验通过</p>
     */
    private static final long MOCK_IMAGE_SIZE_BYTES = 204800L;

    /**
     * 预置图片格式
     */
    private static final String MOCK_IMAGE_FORMAT = "image/png";

    @Override
    public PlatformFileMeta verify(String url) {
        return new PlatformFileMeta(MOCK_IMAGE_SIZE_BYTES, MOCK_IMAGE_FORMAT);
    }
}
