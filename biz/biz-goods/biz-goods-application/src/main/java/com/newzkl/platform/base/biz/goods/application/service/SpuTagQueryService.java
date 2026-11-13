package com.newzkl.platform.base.biz.goods.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.application.provider.GoodsTagProvider;
import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagsRpcQuery;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 商品标签展示组装
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class SpuTagQueryService {
    /**
     * 补充当前分页的商品标签
     * @param page 已校验范围的分页
     * @return 原分页
     */
    public Page<SpuVO> fill(
            Page<SpuVO> page) {
        fill(page.getRecords());
        return page;
    }
    private final GoodsTagProvider provider;

    /**
     * 补充当前请求有权查看的标签
     * @param rows 已完成数据范围校验的商品
     * @return 原商品集合
     */
    public List<SpuVO> fill(List<SpuVO> rows) {
        if (rows.isEmpty()) {
            return rows;
        }
        List<Long> ids = rows.stream().map(SpuVO::getId).filter(Objects::nonNull).distinct().toList();
        rows.forEach(row -> row.setTags(List.of()));
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (identity != null && SecurityUtils.getClientOrNull() == AccountEnum.Client.USER) {
            identity = AccountEnum.Identity.MEMBER;
        }
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(ids);
        query.setIdentityCode(identity == null ? null : identity.getCode());
        try {
            Map<Long, List<DisplayTagVO>> tags = provider.current(query, shortVideoSpuIds(rows)).stream()
                    .collect(Collectors.toMap(SpuTagsVO::spuId, SpuTagsVO::tags));
            rows.forEach(row -> row.setTags(tags.getOrDefault(row.getId(), List.of())));
        } catch (RuntimeException exception) {
            log.error("商品标签补充失败 spuIds={}", ids, exception);
        }
        return rows;
    }

    private static Set<Long> shortVideoSpuIds(List<SpuVO> rows) {
        boolean flagsReady = rows.stream().anyMatch(row -> row.getUploadVideoFlag() != null);
        if (!flagsReady) {
            return null;
        }
        return rows.stream()
                .filter(row -> Integer.valueOf(1).equals(row.getUploadVideoFlag()))
                .map(SpuVO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
}
