package com.newzkl.platform.base.biz.content.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.ChanmamaApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ChanmamaCacheRepository;
import com.newzkl.platform.base.biz.content.domain.config.ChanmamaProperties;
import com.newzkl.platform.base.biz.content.domain.service.ChanmamaCalendarDomain;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaDayReq;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayTrendRes;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 蝉妈妈营销日历领域服务实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChanmamaCalendarDomainImpl implements ChanmamaCalendarDomain {

    /**
     * 日历查询最大跨度
     * @ext 天
     */
    private static final long MAX_CALENDAR_DAYS = 500L;

    /**
     * 节点标题最大长度
     */
    private static final int MAX_TITLE_LENGTH = 200;

    /**
     * 节日类型
     */
    private static final int FESTIVAL_TYPE_MIN = 1;

    /**
     * 营销节点类型
     */
    private static final int FESTIVAL_TYPE_MAX = 4;

    private final ChanmamaApi chanmamaApi;

    private final ChanmamaCacheRepository chanmamaCacheRepository;

    @Override
    public List<ChanmamaCalendarRes> calendar(ChanmamaCalendarReq req) {
        LocalDate start = parseDate(req.getStartTime(), "开始日期");
        LocalDate end = parseDate(req.getEndTime(), "结束日期");
        if (start.isAfter(end)) {
            throw new BusinessException(BaseErrorCode.PARAM, "开始日期不能晚于结束日期");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_CALENDAR_DAYS) {
            throw new BusinessException(BaseErrorCode.PARAM, "日历查询跨度不能超过500天");
        }
        String key = StrUtil.format(CacheKey.CHANMAMA_CALENDAR, req.getStartTime(), req.getEndTime());
        List<ChanmamaCalendarRes> cached = chanmamaCacheRepository.getCalendar(key);
        if (cached != null) {
            return cached;
        }
        log.info("蝉妈妈营销日历回源, key={}", key);
        List<ChanmamaCalendarRes> data = chanmamaApi.marketingCalendar(req);
        List<ChanmamaCalendarRes> result = data == null ? List.of() : data;
        chanmamaCacheRepository.putCalendar(key, result, ChanmamaProperties.calendarTtlSeconds);
        return result;
    }

    @Override
    public ChanmamaDayDetailRes dayDetail(ChanmamaDayReq req) {
        validateDay(req);
        String key = StrUtil.format(CacheKey.CHANMAMA_DAY_DETAIL,
                req.getDay(), req.getFestivalType(), req.getTitle());
        ChanmamaDayDetailRes cached = chanmamaCacheRepository.getDayDetail(key);
        if (cached != null) {
            return cached;
        }
        log.info("蝉妈妈单日热点回源, key={}", key);
        ChanmamaDayDetailRes data = chanmamaApi.dayDetail(req);
        chanmamaCacheRepository.putDayDetail(key, data, ChanmamaProperties.dayTtlSeconds);
        return data;
    }

    @Override
    public ChanmamaDayTrendRes dayTrend(ChanmamaDayReq req) {
        validateDay(req);
        String key = StrUtil.format(CacheKey.CHANMAMA_DAY_TREND,
                req.getDay(), req.getFestivalType(), req.getTitle());
        ChanmamaDayTrendRes cached = chanmamaCacheRepository.getDayTrend(key);
        if (cached != null) {
            return cached;
        }
        log.info("蝉妈妈单日趋势回源, key={}", key);
        ChanmamaDayTrendRes data = chanmamaApi.dayTrend(req);
        chanmamaCacheRepository.putDayTrend(key, data, ChanmamaProperties.dayTtlSeconds);
        return data;
    }

    /**
     * 校验单日查询入参
     *
     * @param req 单日查询入参
     */
    private void validateDay(ChanmamaDayReq req) {
        parseDate(req.getDay(), "节点日期");
        if (StrUtil.isBlank(req.getTitle())) {
            throw new BusinessException(BaseErrorCode.PARAM, "节点标题不能为空");
        }
        if (req.getTitle().length() > MAX_TITLE_LENGTH) {
            throw new BusinessException(BaseErrorCode.PARAM, "节点标题不能超过200个字符");
        }
        if (req.getFestivalType() == null
                || req.getFestivalType() < FESTIVAL_TYPE_MIN
                || req.getFestivalType() > FESTIVAL_TYPE_MAX) {
            throw new BusinessException(BaseErrorCode.PARAM, "节点类型不合法");
        }
    }

    /**
     * 解析 yyyy-MM-dd 日期
     *
     * @param value 日期文本
     * @param field 字段名
     * @return 日期
     */
    private LocalDate parseDate(String value, String field) {
        if (StrUtil.isBlank(value)) {
            throw new BusinessException(BaseErrorCode.PARAM, field + "不能为空");
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new BusinessException(BaseErrorCode.PARAM, field + "格式应为yyyy-MM-dd");
        }
    }
}
