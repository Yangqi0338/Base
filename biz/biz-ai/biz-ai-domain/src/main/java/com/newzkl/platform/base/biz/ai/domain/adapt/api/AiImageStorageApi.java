package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.List;

/**
 * AI 图片存储端口
 *
 * <p>把供应商返回的临时图片转存到平台自有存储, 供长期留存与对外展示;
 * 提交给图像生成供应商前, 也经本端口把平台图片转存到供应商可访问的阿里云 OSS</p>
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

    /**
     * 把平台图片转存到阿里云 OSS, 供图像生成供应商拉取
     *
     * <p>供应商仅认阿里云 OSS 地址, 转存失败即抛异常中断提交, 不降级直传源地址;
     * 对象键按源地址内容哈希固定, 同源重复转存覆盖同一对象, 可安全重试</p>
     *
     * @param sourceUrl 平台图片地址
     * @return 阿里云 OSS 访问地址
     */
    String transferToAliyunOss(String sourceUrl);
}
