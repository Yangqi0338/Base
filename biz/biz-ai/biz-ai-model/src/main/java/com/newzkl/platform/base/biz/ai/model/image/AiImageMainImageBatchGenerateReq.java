package com.newzkl.platform.base.biz.ai.model.image;

/**
 * 商品主图套图批量生成请求
 *
 * <p>任务列表内每个元素对应一个独立主图套图任务, 可分别配置模型、商品图列表、出图比例与补充要求</p>
 */
public class AiImageMainImageBatchGenerateReq extends AiImageBatchGenerateReq<AiImageMainImageGenerateReq> {

    @Override
    protected String idempotentKeyOf(AiImageMainImageGenerateReq task) {
        return task.getIdempotentKey();
    }
}
