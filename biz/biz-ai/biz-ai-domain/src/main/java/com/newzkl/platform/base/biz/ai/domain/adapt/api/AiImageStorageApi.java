package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.List;

/**
 * AI 产出图片存储端口
 *
 * <p>把供应商返回的临时图片转存到平台自有存储, 供长期留存与对外展示</p>
 */
public interface AiImageStorageApi {

    /**
     * 按序转存供应商图片到平台存储
     *
     * <p>整批成功才返回, 任一图片失败即抛异常; 同一任务重复调用写入同一存储位置, 可安全重试</p>
     *
     * @param taskNo       本平台任务号
     * @param providerUrls 供应商原始图片地址
     * @return 平台存储地址, 顺序与入参一致
     */
    List<String> transfer(String taskNo, List<String> providerUrls);
}
