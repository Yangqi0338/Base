package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 选品标签展示组装
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MarketGoodsTagService {
    /**
     * 补充当前分页的商品标签
     *
     * @param <T> 市场商品展示类型
     * @param page 已校验范围的分页
     * @return 原分页
     */
    public <T extends GoodsRelationListVO> Page<T> fill(Page<T> page) {
        fill(page.getRecords());
        return page;
    }
    private final GoodsTagApi api;

    /**
     * 补充当前请求有权查看的标签
     *
     * @param <T> 市场商品展示类型
     * @param rows 已完成数据范围校验的商品
     * @return 原商品集合
     */
    public <T extends GoodsRelationListVO> List<T> fill(List<T> rows) {
        if (rows.isEmpty()) {
            return rows;
        }
        List<Long> ids = rows.stream().map(row -> row.getGoodsId()).filter(Objects::nonNull).distinct().toList();
        rows.forEach(row -> row.setTags(List.of()));
        Map<Long, List<DisplayTagVO>> tags = current(ids);
        rows.forEach(row -> row.setTags(tags.getOrDefault(row.getGoodsId(), List.of())));
        return rows;
    }

    /**
     * 按当前请求批量取得可见标签
     * @param ids 平台原始商品主键
     * @return 按商品分组的授权标签
     */
    public Map<Long, List<DisplayTagVO>> current(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (identity != null && SecurityUtils.getClientOrNull() == AccountEnum.Client.USER) {
            identity = AccountEnum.Identity.MEMBER;
        }
        try {
            return api.current(ids, identity).stream()
                    .collect(Collectors.toMap(SpuTagsVO::spuId, SpuTagsVO::tags));
        } catch (RuntimeException exception) {
            log.error("商品标签补充失败 spuIds={}", ids, exception);
            return Map.of();
        }
    }
}
