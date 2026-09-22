package com.newzkl.platform.base.biz.ai.action.task;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.ClientVisibleGoodsApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * C 端可见开关刷新任务（存量回填与事件丢失兜底共用同一实现）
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
     * 单次执行的最大处理商品数，防止拖垮线上
     */
    private static final int MAX_TOTAL = 20000;

    private final ClientVisibleGoodsApi clientVisibleGoodsApi;

    private final SpuIndexApi spuIndexApi;

    /**
     * 刷新商品 C 端可见开关元数据
     *
     * <p>按商品 ID 游标翻页，逐页重算可见开关并改写向量元数据；首次执行即完成存量回填，
     * 后续周期执行做兜底对齐，单页失败不中断</p>
     *
     * @param param 任务参数，可空
     * @return 执行结果
     */
    @XxlJob("aiRefreshClientGoodsPayload")
    public ReturnT<String> refreshClientGoodsPayload(String param) {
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
            try {
                spuIndexApi.refreshClientPayload(spuIds);
            } catch (Exception e) {
                log.error("商品可见开关刷新失败 cursor={}", cursor, e);
            }
            // 查询按商品 ID 升序，页内最后一个即下一页游标
            cursor = spuIds.get(spuIds.size() - 1);
            total += spuIds.size();
        }
        log.info("C 端可见开关刷新任务结束 total={}", total);
        return new ReturnT<>("SUCCESS");
    }
}