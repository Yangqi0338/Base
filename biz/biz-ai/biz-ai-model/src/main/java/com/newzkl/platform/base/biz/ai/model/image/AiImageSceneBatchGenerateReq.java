package com.newzkl.platform.base.biz.ai.model.image;

/**
 * 场景图批量生成请求
 *
 * <p>任务列表内每个元素对应一个独立场景图任务, 可分别配置模型、商品图、用户意图与出图参数</p>
 */
public class AiImageSceneBatchGenerateReq extends AiImageBatchGenerateReq<AiImageSceneGenerateReq> {

    @Override
    protected String idempotentKeyOf(AiImageSceneGenerateReq task) {
        return task.getIdempotentKey();
    }
}
