package com.newzkl.platform.base.biz.ai.action.task;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.ClientVisibleGoodsApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuPoolApi;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 商品可见开关刷新任务（存量回填与事件丢失兜底共用同一实现）
 *
 * <p>两段遍历：先是商品池驱动，补齐从未被铺货商品的可见开关；再是铺货驱动，
 * 纠正取消选品、铺货删除后残留的开关</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClientPayloadRefreshJob {

    /**
     * 单页商品数
     */
    private static final int PAGE_SIZE = 200;

    /**
     * 单个阶段单次执行的最大处理商品数，防止拖垮线上
     */
    private static final int MAX_TOTAL = 20000;

    private final ClientVisibleGoodsApi clientVisibleGoodsApi;

    private final SpuPoolApi spuPoolApi;

    private final SpuIndexApi spuIndexApi;

    /**
     * 刷新商品可见开关元数据
     *
     * <p>商品池与铺货两条遍历均按商品 ID 游标翻页，逐页重算可见开关并改写向量元数据；
     * 首次执行即完成存量回填，后续周期执行做兜底对齐，单页失败不中断</p>
     *
     * @param param 任务参数，可空
     * @return 执行结果
     */
    @XxlJob("aiRefreshClientGoodsPayload")
    public ReturnT<String> refreshClientGoodsPayload(String param) {
        // 商品池驱动：覆盖从未被任何渠道商铺货的商品
        int poolTotal = refreshBySpuPool();
        // 铺货驱动：覆盖取消选品、铺货删除后仍有点残留的商品
        int stockedTotal = refreshByStockedGoods();
        log.info("C 端可见开关刷新任务结束 spuPool={} stockedGoods={}", poolTotal, stockedTotal);
        return new ReturnT<>("SUCCESS");
    }

    /**
     * 按商品池遍历刷新（游标为商品 ID 升序）
     *
     * @return 本阶段处理的商品数
     */
    private int refreshBySpuPool() {
        long cursor = 0L;
        int total = 0;
        while (total < MAX_TOTAL) {
            List<Long> spuIds;
            try {
                spuIds = spuPoolApi.pageSpuIds(cursor, PAGE_SIZE);
            } catch (Exception e) {
                log.error("商品池游标分页查询失败 cursor={}", cursor, e);
                break;
            }
            if (CollUtil.isEmpty(spuIds)) {
                break;
            }
            refreshQuietly(spuIds);
            // 查询按商品 ID 升序，页内最后一个即下一页游标
            cursor = spuIds.get(spuIds.size() - 1);
            total += spuIds.size();
        }
        logIfCapped("商品池", total);
        return total;
    }

    /**
     * 按铺货记录遍历刷新（游标为商品 ID 升序，刻意不过滤已删除铺货）
     *
     * @return 本阶段处理的商品数
     */
    private int refreshByStockedGoods() {
        long cursor = 0L;
        int total = 0;
        while (total < MAX_TOTAL) {
            List<Long> spuIds;
            try {
                spuIds = clientVisibleGoodsApi.pageStockedSpuIds(cursor, PAGE_SIZE);
            } catch (Exception e) {
                log.error("商品游标分页查询失败 cursor={}", cursor, e);
                break;
            }
            if (CollUtil.isEmpty(spuIds)) {
                break;
            }
            refreshQuietly(spuIds);
            cursor = spuIds.get(spuIds.size() - 1);
            total += spuIds.size();
        }
        logIfCapped("铺货记录", total);
        return total;
    }

    /**
     * 逐页刷新可见开关（单页失败只记日志，由下轮兜底）
     *
     * @param spuIds 本页商品 ID
     */
    private void refreshQuietly(List<Long> spuIds) {
        try {
            spuIndexApi.refreshClientPayload(spuIds);
        } catch (Exception e) {
            log.error("商品可见开关刷新失败 spuIds={}", spuIds, e);
        }
    }

    /**
     * 达到单轮上限时留痕（提示本轮未扫完）
     *
     * @param stage 阶段名
     * @param total 本阶段处理的商品数
     */
    private void logIfCapped(String stage, int total) {
        if (total >= MAX_TOTAL) {
            log.warn("{}阶段达单轮上限，本轮未扫完 total={} max={}", stage, total, MAX_TOTAL);
        }
    }
}