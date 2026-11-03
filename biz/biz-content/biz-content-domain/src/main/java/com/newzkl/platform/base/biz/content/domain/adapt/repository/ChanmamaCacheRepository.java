package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.newzkl.platform.base.biz.content.model.res.ChanmamaCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayTrendRes;

import java.util.List;

/**
 * 蝉妈妈数据缓存仓储
 *
 * <p>只负责按业务键存取, 键由领域服务生成</p>
 *
 * @author KC
 */
public interface ChanmamaCacheRepository {

    /**
     * 读取营销日历缓存
     *
     * @param key 缓存键
     * @return 节点列表, 未命中返回 null
     */
    List<ChanmamaCalendarRes> getCalendar(String key);

    /**
     * 写入营销日历缓存
     *
     * @param key        缓存键
     * @param data       节点列表
     * @param ttlSeconds 缓存时长
     */
    void putCalendar(String key, List<ChanmamaCalendarRes> data, long ttlSeconds);

    /**
     * 读取单日热点详情缓存
     *
     * @param key 缓存键
     * @return 热点详情, 未命中返回 null
     */
    ChanmamaDayDetailRes getDayDetail(String key);

    /**
     * 写入单日热点详情缓存
     *
     * @param key        缓存键
     * @param data       热点详情
     * @param ttlSeconds 缓存时长
     */
    void putDayDetail(String key, ChanmamaDayDetailRes data, long ttlSeconds);

    /**
     * 读取单日趋势缓存
     *
     * @param key 缓存键
     * @return 趋势数据, 未命中返回 null
     */
    ChanmamaDayTrendRes getDayTrend(String key);

    /**
     * 写入单日趋势缓存
     *
     * @param key        缓存键
     * @param data       趋势数据
     * @param ttlSeconds 缓存时长
     */
    void putDayTrend(String key, ChanmamaDayTrendRes data, long ttlSeconds);
}
