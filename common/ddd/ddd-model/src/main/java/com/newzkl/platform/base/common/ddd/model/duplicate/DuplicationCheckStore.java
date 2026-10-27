package com.newzkl.platform.base.common.ddd.model.duplicate;

/**
 * 重复提交占位存储 SPI
 *
 * <p>{@code DuplicationCheckAspect} 与 {@code DuplicationCheckInterceptor} 只关心「占位」语义,
 * 存储实现由此接口抽离。</p>
 *
 * @author KC
 */
public interface DuplicationCheckStore {

    /**
     * 尝试为 key 占位一个时间窗口
     *
     * @param key             判重 key (由调用方按模型拼好)
     * @param intervalSeconds 占位窗口 (秒)
     * @return true = 占位成功 (窗口内首次); false = 窗口内已有相同请求, 属重复提交
     */
    boolean tryOccupy(String key, long intervalSeconds);
}
