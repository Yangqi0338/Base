package com.newzkl.platform.base.biz.ai.domain.adapt.repository;
/**
 * 视频生成额度持久化端口
 */
public interface AiVideoQuotaRepository {
    /**
     * 查询当前占用数量
     * @return 已占用的槽位数
     */
    int countHeld();
    /**
     * 预占生成槽位
     * @param taskNo 平台任务号
     * @return 是否成功预占
     */
    boolean hold(String taskNo);
    /**
     * 释放生成槽位
     * @param taskNo 平台任务号
     * @return 是否由本次释放
     */
    boolean release(String taskNo);
}
