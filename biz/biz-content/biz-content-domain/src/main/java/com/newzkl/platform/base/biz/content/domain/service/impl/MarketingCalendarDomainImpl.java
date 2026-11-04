package com.newzkl.platform.base.biz.content.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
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
import java.time.temporal.ChronoUnit;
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
            LocalDate resolvedEndDay = resolveEndDay(dto.getDay(), dto.getEndDay(),
                    dto.getDayTrend(), dto.getRangeText());
            dto.setEndDay(resolvedEndDay);
            dto.setRangeText(resolveRangeText(dto.getDay(), resolvedEndDay, dto.getRangeText()));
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
        MarketingCalendarRes res = TransferUtils.transfer(dto, MarketingCalendarRes::new);
        if (res == null) {
            return null;
        }
        LocalDate resolvedEndDay = resolveEndDay(res.getDay(), res.getEndDay(),
                res.getDayTrend(), res.getRangeText());
        res.setEndDay(resolvedEndDay);
        res.setRangeText(resolveRangeText(res.getDay(), resolvedEndDay, res.getRangeText()));
        res.setDayDetail(limitList(res.getDayDetail(), MarketingProperties.dayDetailLimit));
        res.setDayTrend(takeAround(res.getDayTrend(), res.getDay(), MarketingProperties.trendDays));
        res.setLastYearTrends(takeAround(res.getLastYearTrends(),
                res.getDay() == null ? null : res.getDay().minusYears(1), MarketingProperties.trendDays));
        return res;
    }

    /**
     * 重算节点结束日期
     *
     * <p>仅多日节点且上游 endDay 不晚于 day 时，用趋势最后日期兜底</p>
     *
     * @param day       开始日期
     * @param endDay    上游结束日期
     * @param trends    趋势
     * @param rangeText 上游范围文案
     * @return 结束日期
     */
    private LocalDate resolveEndDay(LocalDate day, LocalDate endDay,
                                    List<MarketingTrendPointInfo> trends, String rangeText) {
        if (day == null) {
            return endDay;
        }
        boolean multiDay = StrUtil.isNotBlank(rangeText) && rangeText.contains("~");
        if (multiDay && (endDay == null || !endDay.isAfter(day))) {
            LocalDate lastDate = trends == null ? null : trends.stream()
                    .map(MarketingTrendPointInfo::getDate)
                    .filter(it -> it != null)
                    .max(LocalDate::compareTo)
                    .orElse(null);
            if (lastDate != null && lastDate.isAfter(day)) {
                return lastDate;
            }
        }
        return endDay;
    }

    /**
     * 重算范围文案
     *
     * @param day       开始日期
     * @param endDay    结束日期
     * @param rangeText 原范围文案
     * @return 范围文案
     */
    private String resolveRangeText(LocalDate day, LocalDate endDay, String rangeText) {
        if (day != null && endDay != null && endDay.isAfter(day)) {
            return day + "~" + endDay;
        }
        return rangeText;
    }

    /**
     * 限制列表条数
     *
     * @param list  列表
     * @param limit 上限
     * @param <T>   元素类型
     * @return 截断后的列表
     */
    private <T> List<T> limitList(List<T> list, int limit) {
        if (list == null || limit <= 0 || list.size() <= limit) {
            return list;
        }
        return List.copyOf(list.subList(0, limit));
    }

    /**
     * 以中心日期取趋势窗口
     *
     * @param points 趋势点
     * @param center 中心日期
     * @param limit  条数
     * @return 窗口内趋势点
     */
    private List<MarketingTrendPointInfo> takeAround(List<MarketingTrendPointInfo> points,
                                                     LocalDate center, int limit) {
        if (points == null || points.isEmpty() || limit <= 0 || points.size() <= limit) {
            return points;
        }
        int closest = 0;
        long minDistance = Long.MAX_VALUE;
        if (center != null) {
            for (int i = 0; i < points.size(); i++) {
                LocalDate date = points.get(i).getDate();
                if (date == null) {
                    continue;
                }
                long distance = Math.abs(ChronoUnit.DAYS.between(date, center));
                if (distance < minDistance) {
                    minDistance = distance;
                    closest = i;
                }
            }
        }
        int start = Math.max(0, closest - (limit - 1) / 2);
        int end = Math.min(points.size(), start + limit);
        start = Math.max(0, end - limit);
        return List.copyOf(points.subList(start, end));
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
