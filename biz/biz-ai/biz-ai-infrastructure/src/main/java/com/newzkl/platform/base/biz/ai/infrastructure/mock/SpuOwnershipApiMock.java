package com.newzkl.platform.base.biz.ai.infrastructure.mock;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuOwnershipApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 商品归属校验端口临时联调桩
 *
 * <p>TODO 临时联调代码, 联调完成后删除; 开启 {@code platform.ai.video.mock-enabled=true} 后
 * 任意商品均视为存在且属于当前账号, 不访问 goods 域</p>
 */
@Component
@Primary
@ConditionalOnProperty(prefix = "platform.ai.video", name = "mock-enabled", havingValue = "true")
public class SpuOwnershipApiMock implements SpuOwnershipApi {

    @Override
    public void requireOwned(Long accountId, Long spuId) {
        // 联调桩不做商品归属校验
    }
}
