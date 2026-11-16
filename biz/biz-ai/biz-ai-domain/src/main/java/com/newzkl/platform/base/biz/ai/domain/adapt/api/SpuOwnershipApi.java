package com.newzkl.platform.base.biz.ai.domain.adapt.api;

/**
 * 商品归属校验端口
 *
 * <p>AI 生成视频携带 SPU 时, 在预扣与提交前确认商品存在且属于当前账号</p>
 */
public interface SpuOwnershipApi {

    /**
     * 校验商品存在且属于指定账号
     *
     * @param accountId 账号 ID
     * @param spuId     商品主键
     */
    void requireOwned(Long accountId, Long spuId);
}
