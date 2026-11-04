package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MarketingCalendarRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.MarketingChanmamaCalendarDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MarketingChanmamaCalendarDO;
import com.newzkl.platform.base.biz.content.model.dto.MarketingChanmamaCalendarDTO;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 营销日历仓储实现
 *
 * @author KC
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MarketingCalendarRepositoryImpl extends RepositorySupport implements MarketingCalendarRepository {

    private final MarketingChanmamaCalendarDAO marketingChanmamaCalendarDAO;

    @Override
    public List<MarketingChanmamaCalendarDTO> list(LocalDate start, LocalDate end,
                                                   List<MarketingEnum.FestivalType> festivalTypes, String title) {
        List<MarketingChanmamaCalendarDO> rows = marketingChanmamaCalendarDAO.selectList(
                marketingChanmamaCalendarDAO.getLw(start, end, festivalTypes, title));
        return TransferUtils.transfers(rows, MarketingChanmamaCalendarDTO.class);
    }

    @Override
    public MarketingChanmamaCalendarDTO findByKey(LocalDate day,
                                                  MarketingEnum.FestivalType festivalType, String title) {
        MarketingChanmamaCalendarDO row = marketingChanmamaCalendarDAO.selectOne(
                marketingChanmamaCalendarDAO.getLwByKey(day, festivalType, title));
        return TransferUtils.transfer(row, MarketingChanmamaCalendarDTO.class);
    }

    @Override
    public void insert(MarketingChanmamaCalendarDTO dto) {
        marketingChanmamaCalendarDAO.insert(TransferUtils.transfer(dto, MarketingChanmamaCalendarDO.class));
    }

    @Override
    public void update(MarketingChanmamaCalendarDTO dto) {
        marketingChanmamaCalendarDAO.updateById(TransferUtils.transfer(dto, MarketingChanmamaCalendarDO.class));
    }

    @Override
    public Set<MarketingEnum.FestivalType> getFestivalTypes(Long accountId) {
        if (accountId == null) {
            return Set.of();
        }
        String json = RedisUtil.get(StrUtil.format(CacheKey.MARKETING_FESTIVAL_TYPES, accountId));
        if (StrUtil.isBlank(json)) {
            return Set.of();
        }
        try {
            List<Integer> codes = JSONUtil.toList(json, Integer.class);
            Set<MarketingEnum.FestivalType> result = new LinkedHashSet<>();
            codes.stream()
                    .map(MarketingEnum.FestivalType::getByCode)
                    .filter(it -> it != null)
                    .forEach(result::add);
            return result;
        } catch (Exception e) {
            log.warn("营销节点关注集合解析失败, accountId={}", accountId);
            return Set.of();
        }
    }

    @Override
    public void replaceFestivalTypes(Long accountId, Collection<MarketingEnum.FestivalType> festivalTypes) {
        if (accountId == null) {
            return;
        }
        String key = StrUtil.format(CacheKey.MARKETING_FESTIVAL_TYPES, accountId);
        if (festivalTypes == null || festivalTypes.isEmpty()) {
            RedisUtil.del(key);
            return;
        }
        List<Integer> codes = festivalTypes.stream()
                .filter(it -> it != null)
                .map(MarketingEnum.FestivalType::getCode)
                .distinct()
                .toList();
        RedisUtil.set(key, JSONUtil.toJsonStr(codes));
    }
}
