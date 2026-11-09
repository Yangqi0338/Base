package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;

/**
 * 生图场景策略
 *
 * <p>每个场景一张卡片: 负责该场景的默认参数注入与绘制指令装配, 新增场景卡片时只增实现</p>
 */
public interface AiImageSceneStrategy {

    /**
     * 支持的场景卡片
     *
     * @return 场景
     */
    AiEnum.ModelSceneCode scene();

    /**
     * 装配绘制指令
     *
     * @param req 绘制请求(含用户提交的场景参数)
     * @return 供应商无关的绘制指令
     */
    AiImageDrawCommand build(AiImageDrawRequest req);
}
