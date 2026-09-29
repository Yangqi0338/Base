package com.newzkl.platform.base.biz.ai.domain.image;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import org.springframework.stereotype.Component;

/**
 * 生图提示词解析
 *
 * <p>提示词模板仅用于前端推荐，生成时只使用用户选择并编辑后的最终文本</p>
 */
@Component
public class AiImagePromptResolver {

    /**
     * 解析商品描述
     *
     * @param scene    场景卡片
     * @param supplied 供应商填写的描述
     * @return 用户最终提交的提示词, 为空返回 null
     */
    public String resolve(AiImageScene scene, String supplied) {
        if (StrUtil.isNotBlank(supplied)) {
            return supplied;
        }
        return StrUtil.emptyToNull(supplied);
    }
}
