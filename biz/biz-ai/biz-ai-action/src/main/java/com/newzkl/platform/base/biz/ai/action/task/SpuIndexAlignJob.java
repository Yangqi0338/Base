package com.newzkl.platform.base.biz.ai.action.task;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.GoodsCatalogApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.ai.model.goods.SpuSnapshot;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品向量索引对齐任务（存量重建与事件丢失兜底共用同一实现）
 *
 * <p>商品池游标翻页，逐页按实时在架状态二分：在架商品补齐缺失的索引，非在架商品摘除已有的索引；
 * 建点与摘点均先判索引是否已存在，已存在的不重建、不存在的不删除；单页失败不中断，重活勿挂高频 cron</p>
 *
 * @author Reach
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpuIndexAlignJob {

    /**
     * 单页商品数
     */
    private static final int PAGE_SIZE = 200;

    /**
     * 单次执行的最大处理商品数，防止拖垮线上
     */
    private static final int MAX_TOTAL = 20000;

    private final GoodsCatalogApi goodsCatalogApi;

    private final SpuIndexApi spuIndexApi;

    /**
     * 对齐商品向量索引
     *
     * <p>首次执行即完成存量重建，后续低频执行做兜底对齐</p>
     *
     * @param param 任务参数，可空
     * @return 执行结果
     */
    @XxlJob("aiAlignSpuIndex")
    public ReturnT<String> alignSpuIndex(String param) {
        long cursor = 0L;
        int total = 0;
        while (total < MAX_TOTAL) {
            List<Long> spuIds;
            try {
                spuIds = goodsCatalogApi.pageAuditPassedSpuIds(cursor, PAGE_SIZE);
            } catch (Exception e) {
                log.error("商品池游标分页查询失败 cursor={}", cursor, e);
                break;
            }
            if (CollUtil.isEmpty(spuIds)) {
                break;
            }
            alignBatch(spuIds);
            // 查询按商品 ID 升序，页内最后一个即下一页游标
            cursor = spuIds.get(spuIds.size() - 1);
            total += spuIds.size();
        }
        if (total >= MAX_TOTAL) {
            log.warn("商品向量索引对齐达单轮上限，本轮未扫完 total={} max={}", total, MAX_TOTAL);
        }
        log.info("商品向量索引对齐任务结束 total={}", total);
        return new ReturnT<>("SUCCESS");
    }

    /**
     * 单页对齐（在架补齐缺失索引、非在架摘除已有索引，单页失败只记日志）
     *
     * @param spuIds 本页商品 ID
     */
    private void alignBatch(List<Long> spuIds) {
        Set<Long> onShelfIds;
        try {
            onShelfIds = goodsCatalogApi.listSnapshots(spuIds).stream()
                    .filter(SpuSnapshot::isOnShelf)
                    .map(snapshot -> snapshot.getIndexSource().getSpuId())
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            log.error("商品快照取数失败，跳过本页 spuIdCount={}, {}", spuIds.size(), e.getMessage());
            return;
        }
        List<Long> onShelfList = new ArrayList<>();
        List<Long> offShelfList = new ArrayList<>();
        for (Long spuId : spuIds) {
            (onShelfIds.contains(spuId) ? onShelfList : offShelfList).add(spuId);
        }
        spuIndexApi.indexIfAbsent(onShelfList);
        spuIndexApi.removeIfExists(offShelfList);
        log.info("索引对齐本页完成 size={} onShelf={} offShelf={}", spuIds.size(), onShelfList.size(), offShelfList.size());
    }
}