package com.newzkl.platform.base.biz.ai.domain.image;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.ContentTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 生图提示词解析
 *
 * <p>供应商未填商品描述时, 取该场景下运营配置的启用提示词模板兜底, 让供应商零填写即可出图</p>
 */
@Component
@RequiredArgsConstructor
public class AiImagePromptResolver {

    /**
     * 生图提示词模板类型
     */
    private static final String TYPE_IMAGE_PROMPT = "IMAGE_PROMPT";

    private final ContentTemplateRepository contentTemplateRepository;

    /**
     * 解析商品描述
     *
     * @param scene    场景卡片
     * @param supplied 供应商填写的描述
     * @return 供应商描述原样返回, 为空时回落到场景提示词模板, 仍为空返回 null
     */
    public String resolve(AiImageScene scene, String supplied) {
        if (StrUtil.isNotBlank(supplied)) {
            return supplied;
        }
        return contentTemplateRepository.findEnabled(TYPE_IMAGE_PROMPT, scene.name())
                .map(ContentTemplateDTO::getContent)
                .filter(StrUtil::isNotBlank)
                .orElse(null);
    }
}
