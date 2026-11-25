package com.newzkl.platform.base.biz.ai.model.image;

/**
 * 白底图批量生成请求
 *
 * <p>任务列表内每个元素对应一个独立白底图任务, 可分别配置模型、商品图、广告文案与出图比例</p>
 */
public class AiImageWhiteBackgroundBatchGenerateReq
        extends AiImageBatchGenerateReq<AiImageWhiteBackgroundGenerateReq> {

    @Override
    protected String idempotentKeyOf(AiImageWhiteBackgroundGenerateReq task) {
        return task.getIdempotentKey();
    }
}
