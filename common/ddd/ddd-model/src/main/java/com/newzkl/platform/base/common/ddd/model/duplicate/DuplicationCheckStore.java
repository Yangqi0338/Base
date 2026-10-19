package com.newzkl.platform.base.common.ddd.model.duplicate;

/**
 * 重复提交占位存储 SPI
 *
 * <p>{@code DuplicationCheckAspect} (ddd-domain, 兜非 controller 方法) 与
 * {@code DuplicationCheckInterceptor} (ddd-action, 全局拦 web 写端点) 只关心「占位」语义,
 * 存储实现由此接口抽离, 默认实现 = core-redis 的 {@code RedissonDuplicationCheckStore}
 * (Redis 原子占位)。接口落 ddd-model 的原因: core-redis 已依赖 ddd-model,
 * 此处不新增 core → ddd 反向依赖</p>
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
