package com.newzkl.platform.base.biz.ai.domain.image.strategy;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageSceneStrategy;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import org.springframework.stereotype.Component;

/**
 * 商品详情页套图策略
 *
 * <p>产品白底图与内容要求产出 5 屏商详长图, 固定按 5 张计费;
 * 拼合长图为附赠产出, 不计费; 内容要求可空, 供应商该接口不接收比例</p>
 */
@Component
public class DetailPageSetImageStrategy implements AiImageSceneStrategy {

    @Override
    public AiEnum.ModelSceneCode scene() {
        return AiEnum.ModelSceneCode.DETAIL_PAGE_SET;
    }

    @Override
    public AiImageDrawCommand build(AiImageDrawRequest req) {
        return new AiImageDrawCommand(req.getModelId(), AiEnum.ModelSceneCode.DETAIL_PAGE_SET,
                req.getImageUrls(), StrUtil.emptyToNull(req.getUserPrompt()), 5,
                null, null, null, null, req.getSpuId());
    }
}
