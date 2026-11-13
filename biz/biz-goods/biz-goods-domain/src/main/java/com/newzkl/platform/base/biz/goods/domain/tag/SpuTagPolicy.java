package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 商品标签展示策略
 */
@Service
@Slf4j
public class SpuTagPolicy {
    private static final Comparator<DisplayTagVO> STABLE_ORDER = Comparator.comparing(DisplayTagVO::code);

    /**
     * 生成当前标签视图
     *
     * @param tags 当前命中结果
     * @param identity 当前有效身份
     * @param now 批次查询时间
     * @return 全部授权标签
     */
    public List<DisplayTagVO> current(List<SpuTagDTO> tags, Identity identity, LocalDateTime now) {
        return historical(capture(tags, now), identity);
    }

    /**
     * 生成历史标签视图
     *
     * @param tags 历史完整快照
     * @param identity 当前有效身份
     * @return 授权历史标签
     */
    public List<DisplayTagVO> historical(List<DisplayTagVO> tags, Identity identity) {
        List<DisplayTagVO> visible = new ArrayList<>();
        for (DisplayTagVO tag : tags) {
            SpuTagDefinition definition = SpuTagDefinition.fromCode(tag.code());
            if (definition == null) {
                log.warn("忽略未知商品标签 code={}", tag.code());
                continue;
            }
            if (invalidDeliveryDays(definition, tag.deliveryDays())) {
                log.warn("忽略参数非法的商品标签 code={} deliveryDays={}", tag.code(), tag.deliveryDays());
                continue;
            }
            if (definition.visibleTo(identity)) {
                visible.add(new DisplayTagVO(definition.getCode(), deliveryDays(definition, tag.deliveryDays())));
            }
        }
        visible.sort(STABLE_ORDER);
        return List.copyOf(visible);
    }

    /**
     * 生成完整标签快照
     *
     * @param tags 当前命中结果
     * @param now 采集时间
     * @return 全部有效标签事实
     */
    public List<DisplayTagVO> capture(List<SpuTagDTO> tags, LocalDateTime now) {
        List<DisplayTagVO> captured = new ArrayList<>();
        for (SpuTagDTO tag : tags) {
            SpuTagDefinition definition = tag.getTagCode();
            if (definition == null || !definition.isEnabled()
                    || tag.getEffectiveTime() != null && now.isBefore(tag.getEffectiveTime())
                    || tag.getExpireTime() != null && !now.isBefore(tag.getExpireTime())) {
                continue;
            }
            if (invalidDeliveryDays(definition, tag.getDeliveryDays())) {
                log.warn("忽略参数非法的商品标签 spuId={} code={} deliveryDays={}",
                        tag.getSpuId(), definition.getCode(), tag.getDeliveryDays());
                continue;
            }
            captured.add(new DisplayTagVO(definition.getCode(), deliveryDays(definition, tag.getDeliveryDays())));
        }
        captured.sort(STABLE_ORDER);
        return List.copyOf(captured);
    }

    private static Integer deliveryDays(SpuTagDefinition definition, Integer deliveryDays) {
        return definition == SpuTagDefinition.DELIVERY_TIME ? deliveryDays : null;
    }

    private static boolean invalidDeliveryDays(SpuTagDefinition definition, Integer deliveryDays) {
        return definition == SpuTagDefinition.DELIVERY_TIME && deliveryDays != null && deliveryDays <= 0;
    }
}
