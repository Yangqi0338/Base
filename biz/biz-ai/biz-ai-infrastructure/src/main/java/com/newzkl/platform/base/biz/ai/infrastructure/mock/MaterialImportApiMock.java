package com.newzkl.platform.base.biz.ai.infrastructure.mock;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoMaterialImportCommand;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 素材库导入端口临时联调桩
 *
 * <p>TODO 临时联调代码, 联调完成后删除; 开启 {@code platform.ai.video.mock-enabled=true} 后
 * 替代素材库: 导入状态固定返回未导入, 视频转存商品短视频直接跳过, 不访问 content 域</p>
 */
@Component
@Primary
@ConditionalOnProperty(prefix = "platform.ai.video", name = "mock-enabled", havingValue = "true")
public class MaterialImportApiMock implements MaterialImportApi {

    @Override
    public List<String> importedTaskNos(Long accountId, List<String> taskNos) {
        return List.of();
    }

    @Override
    public void importSpuVideo(AiVideoMaterialImportCommand command) {
        // 联调桩不写素材库
    }
}
