package com.newzkl.platform.base.biz.content.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.ChanmamaApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MarketingCalendarRepository;
import com.newzkl.platform.base.biz.content.domain.config.MarketingProperties;
import com.newzkl.platform.base.biz.content.domain.service.MarketingCalendarDomain;
import com.newzkl.platform.base.biz.content.model.dto.MarketingChanmamaCalendarDTO;
import com.newzkl.platform.base.biz.content.model.dto.MarketingTrendDTO;
import com.newzkl.platform.base.biz.content.model.query.MarketingCalendarQuery;
import com.newzkl.platform.base.biz.content.model.req.MarketingCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.MarketingDayReq;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarOverviewRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingHotspotInfo;
import com.newzkl.platform.base.biz.content.model.res.MarketingTrendPointInfo;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 营销日历领域服务实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MarketingCalendarDomainImpl implements MarketingCalendarDomain {

    private final ChanmamaApi chanmamaApi;

    private final MarketingCalendarRepository marketingCalendarRepository;

    @Override
    public MarketingCalendarOverviewRes overview(MarketingCalendarQuery query, Long accountId) {
        if (accountId == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "当前账号未登录");
        }
        MarketingCalendarQuery condition = query == null ? new MarketingCalendarQuery() : query;
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(MarketingProperties.rangeDays);
        LocalDate end = today.plusDays(MarketingProperties.rangeDays);

        List<MarketingEnum.FestivalType> filterTypes = resolveFilterTypes(condition, accountId);
        List<MarketingChanmamaCalendarDTO> rows = marketingCalendarRepository.list(
                start, end, filterTypes, condition.getTitle());
        List<MarketingCalendarRes> list = rows.stream().map(this::toRes).toList();

        MarketingCalendarOverviewRes result = new MarketingCalendarOverviewRes();
        result.setFestivalTypes(filterTypes);
        result.setList(list);
        return result;
    }

    @Override
    public void sync() {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(MarketingProperties.rangeDays);
        LocalDate end = today.plusDays(MarketingProperties.rangeDays);

        MarketingCalendarReq req = new MarketingCalendarReq();
        req.setStartTime(start.toString());
        req.setEndTime(end.toString());
        List<MarketingCalendarRes> upstream = chanmamaApi.marketingCalendar(req);
        for (MarketingCalendarRes item : upstream) {
            if (item.getDay() == null || item.getFestivalType() == null || item.getTitle() == null) {
                continue;
            }
            MarketingChanmamaCalendarDTO existing = marketingCalendarRepository.findByKey(
                    item.getDay(), item.getFestivalType(), item.getTitle());
            boolean needFetch = needFetchDetail(existing, today);
            List<MarketingHotspotInfo> detail = existing == null ? null : existing.getDayDetail();
            List<MarketingTrendPointInfo> dayTrend = existing == null ? null : existing.getDayTrend();
            List<MarketingTrendPointInfo> lastYearTrends =
                    existing == null ? null : existing.getLastYearTrends();
            if (needFetch) {
                MarketingDayReq dayReq = new MarketingDayReq();
                dayReq.setDay(item.getDay().toString());
                dayReq.setTitle(item.getTitle());
                dayReq.setFestivalType(item.getFestivalType().getCode());
                detail = chanmamaApi.dayDetail(dayReq);
                sleep();
                MarketingTrendDTO trend = chanmamaApi.dayTrend(dayReq);
                dayTrend = trend == null ? null : trend.getTrends();
                lastYearTrends = trend == null ? null : trend.getLastYearTrends();
                sleep();
            }
            MarketingChanmamaCalendarDTO dto = existing == null
                    ? new MarketingChanmamaCalendarDTO() : existing;
            dto.setDay(item.getDay());
            dto.setEndDay(item.getEndDay());
            dto.setFestivalType(item.getFestivalType());
            dto.setRangeText(item.getRangeText());
            dto.setSurge(item.getSurge());
            dto.setTitle(item.getTitle());
            dto.setDayDetail(detail);
            dto.setDayTrend(dayTrend);
            dto.setLastYearTrends(lastYearTrends);
            if (existing == null) {
                marketingCalendarRepository.insert(dto);
            } else {
                marketingCalendarRepository.update(dto);
            }
        }
    }

    /**
     * 解析本次筛选类型
     *
     * @param query     查询条件
     * @param accountId 账号 ID
     * @return 节点类型列表
     */
    private List<MarketingEnum.FestivalType> resolveFilterTypes(MarketingCalendarQuery query, Long accountId) {
        if (CollUtil.isNotEmpty(query.getFestivalTypes())) {
            marketingCalendarRepository.replaceFestivalTypes(accountId, query.getFestivalTypes());
            return query.getFestivalTypes();
        }
        Set<MarketingEnum.FestivalType> stored = marketingCalendarRepository.getFestivalTypes(accountId);
        if (!stored.isEmpty()) {
            return List.copyOf(new LinkedHashSet<>(stored));
        }
        return List.of(MarketingEnum.FestivalType.values());
    }

    /**
     * 判断是否需要拉取单日明细
     *
     * @param existing 已有数据
     * @param today    今天
     * @return 需要拉取返回 true
     */
    private boolean needFetchDetail(MarketingChanmamaCalendarDTO existing, LocalDate today) {
        if (existing == null || existing.getDayDetail() == null
                || existing.getDayTrend() == null || existing.getLastYearTrends() == null) {
            return true;
        }
        return existing.getUpdateTime() == null || !existing.getUpdateTime().toLocalDate().equals(today);
    }

    /**
     * 转换平台出参
     *
     * @param dto 内部数据
     * @return 平台出参
     */
    private MarketingCalendarRes toRes(MarketingChanmamaCalendarDTO dto) {
        return TransferUtils.transfer(dto, MarketingCalendarRes::new);
    }

    /**
     * 串行调用间隔
     */
    private void sleep() {
        if (MarketingProperties.syncSleepMillis <= 0) {
            return;
        }
        try {
            Thread.sleep(MarketingProperties.syncSleepMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(BaseErrorCode.BUSY, "营销日历同步被中断");
        }
    }
}
