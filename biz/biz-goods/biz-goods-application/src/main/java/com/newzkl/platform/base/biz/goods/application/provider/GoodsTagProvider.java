package com.newzkl.platform.base.biz.goods.application.provider;

import com.newzkl.platform.base.biz.goods.facade.GoodsTagFacade;
import com.newzkl.platform.base.biz.goods.facade.model.*;
import com.newzkl.platform.base.biz.goods.domain.tag.*;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 商品标签跨域服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class GoodsTagProvider implements GoodsTagFacade {
    private final SpuTagDomain domain;
    private final DeliveryTimeTagDomain deliveryTimeTagDomain;
    private final ShortVideoTagDomain shortVideoTagDomain;
    private final FreeShippingTagDomain freeShippingTagDomain;
    private final HighMarginTagDomain highMarginTagDomain;
    private final NewProductTagDomain newProductTagDomain;
    private final SpuTagPolicy policy;

    @Override
    public List<SpuTagsVO> current(GoodsTagsRpcQuery query) {
        return current(query, null);
    }

    /**
     * 查询当前可见标签，调用方已判断短视频时复用
     *
     * @param query 身份与商品范围
     * @param shortVideoSpuIds 已判断有短视频的 SPU；null 表示由本服务查询
     * @return 可见标签
     */
    public List<SpuTagsVO> current(GoodsTagsRpcQuery query, Set<Long> shortVideoSpuIds) {
        List<Long> ids = ids(query.getSpuIds());
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, List<SpuTagDTO>> tags = merged(ids, shortVideoSpuIds);
        LocalDateTime now = LocalDateTime.now();
        Identity identity = Identity.getByCode(query.getIdentityCode());
        return ids.stream().map(id -> new SpuTagsVO(id,
                policy.current(tags.getOrDefault(id, List.of()), identity, now))).toList();
    }

    @Override
    public List<SpuTagsVO> capture(GoodsTagCaptureRpcQuery query) {
        List<Long> ids = ids(query.getSpuIds());
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, List<SpuTagDTO>> tags = merged(ids, null);
        LocalDateTime now = LocalDateTime.now();
        return ids.stream().map(id -> new SpuTagsVO(id,
                policy.capture(tags.getOrDefault(id, List.of()), now))).toList();
    }

    @Override
    public List<SpuTagsVO> historical(GoodsTagHistoryRpcQuery query) {
        if (query.getSnapshots() == null || query.getSnapshots().isEmpty()) {
            return List.of();
        }
        Identity identity = Identity.getByCode(query.getIdentityCode());
        return query.getSnapshots().stream().map(snapshot -> new SpuTagsVO(snapshot.spuId(),
                policy.historical(snapshot.tags(), identity))).toList();
    }

    @Override
    public void maintain(GoodsTagMaintainRpcCommand command) {
        if (command.getItems() == null || command.getItems().isEmpty()) {
            return;
        }
        List<GoodsTagMaintainItem> validItems = command.getItems().stream()
                .filter(Objects::nonNull)
                .toList();
        if (validItems.isEmpty()) {
            return;
        }
        Map<SpuTagDefinition, List<GoodsTagMaintainItem>> grouped = new LinkedHashMap<>();
        for (GoodsTagMaintainItem item : validItems) {
            ThrowsException.isTrue(item.getHit() == null, SpuErrorCode.TAG_INVALID);
            SpuTagDefinition definition = SpuTagDefinition.fromCode(item.getTagCode());
            ThrowsException.isTrue(definition == null, SpuErrorCode.TAG_INVALID);
            grouped.computeIfAbsent(definition, key -> new ArrayList<>()).add(item);
        }
        grouped.forEach((definition, items) -> {
            List<SpuTagDTO> hits = new ArrayList<>();
            List<Long> misses = new ArrayList<>();
            for (GoodsTagMaintainItem item : items) {
                if (!item.getHit()) {
                    if (item.getSpuId() != null) {
                        misses.add(item.getSpuId());
                    }
                    continue;
                }
                SpuTagDTO tag = new SpuTagDTO();
                tag.setSpuId(item.getSpuId());
                tag.setTagCode(definition);
                tag.setEffectiveTime(item.getEffectiveTime());
                tag.setExpireTime(item.getExpireTime());
                hits.add(tag);
            }
            if (!hits.isEmpty()) {
                domain.maintainBatch(hits);
            }
            if (!misses.isEmpty()) {
                domain.removeBatch(definition, misses);
            }
        });
    }

    @Override
    public List<SpuTagCodeVO> persisted(GoodsTagPersistedRpcQuery query) {
        if (query.getTagCodes() == null || query.getTagCodes().isEmpty()) {
            return List.of();
        }
        List<SpuTagDefinition> codes = query.getTagCodes().stream()
                .map(SpuTagDefinition::fromCode)
                .filter(definition -> definition != null)
                .toList();
        if (codes.isEmpty()) {
            return List.of();
        }
        return domain.listByCodes(codes).stream()
                .map(tag -> new SpuTagCodeVO(tag.getSpuId(), tag.getTagCode().getCode()))
                .toList();
    }

    private Map<Long, List<SpuTagDTO>> merged(List<Long> ids, Set<Long> shortVideoSpuIds) {
        Map<Long, List<SpuTagDTO>> merged = domain.list(ids).stream()
                .collect(Collectors.groupingBy(SpuTagDTO::getSpuId));
        merged.values().forEach(list -> list.removeIf(tag ->
                tag.getTagCode() != null && tag.getTagCode().isDerived()));
        append(merged, deliveryTimeTagDomain.derive(ids));
        append(merged, shortVideoTags(ids, shortVideoSpuIds));
        append(merged, freeShippingTags(ids));
        append(merged, highMarginTagDomain.derive(ids));
        append(merged, newProductTagDomain.derive(ids));
        return merged;
    }

    private List<SpuTagDTO> freeShippingTags(List<Long> ids) {
        try {
            return freeShippingTagDomain.derive(ids);
        } catch (RuntimeException exception) {
            log.error("包邮标签派生失败 spuIds={}", ids, exception);
            return List.of();
        }
    }

    private List<SpuTagDTO> shortVideoTags(List<Long> ids, Set<Long> shortVideoSpuIds) {
        if (shortVideoSpuIds != null) {
            return shortVideoSpuIds.stream().map(this::shortVideoTag).toList();
        }
        try {
            return shortVideoTagDomain.derive(ids);
        } catch (RuntimeException exception) {
            log.error("短视频标签派生失败 spuIds={}", ids, exception);
            return List.of();
        }
    }

    private SpuTagDTO shortVideoTag(Long spuId) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(spuId);
        tag.setTagCode(SpuTagDefinition.SHORT_VIDEO);
        return tag;
    }

    private static void append(Map<Long, List<SpuTagDTO>> merged, List<SpuTagDTO> derived) {
        derived.forEach(tag -> merged.computeIfAbsent(tag.getSpuId(), key -> new ArrayList<>()).add(tag));
    }

    private static List<Long> ids(List<Long> ids) {
        return ids == null ? List.of() : ids.stream().filter(Objects::nonNull).distinct().toList();
    }
}
