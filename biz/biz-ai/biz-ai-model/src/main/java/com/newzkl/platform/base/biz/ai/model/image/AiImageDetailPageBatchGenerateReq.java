package com.newzkl.platform.base.biz.ai.model.image;

/**
 * 商品详情页套图批量生成请求
 *
 * <p>任务列表内每个元素对应一个独立详情页套图任务, 可分别配置模型、产品白底图与内容要求</p>
 */
public class AiImageDetailPageBatchGenerateReq extends AiImageBatchGenerateReq<AiImageDetailPageGenerateReq> {

    @Override
    protected String idempotentKeyOf(AiImageDetailPageGenerateReq task) {
        return task.getIdempotentKey();
    }
}
