package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.model.tag.*;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SpuTagVisibilityTest {
    private final SpuTagPolicy policy = new SpuTagPolicy();
    private final LocalDateTime now = LocalDateTime.of(2026, 11, 13, 12, 0);

    @Test
    void eachIdentityUsesTheApprovedVisibilityInsteadOfMergingRoles() {
        List<SpuTagDTO> tags = List.of(tag(SpuTagDefinition.HIGH_MARGIN), tag(SpuTagDefinition.NEW_PRODUCT));
        for (Identity identity : Identity.values()) {
            List<String> expected = switch (identity) {
                case PLATFORM, EMP, CHANNEL, MMT_CHANNEL -> List.of("HIGH_MARGIN", "NEW_PRODUCT");
                default -> List.of("NEW_PRODUCT");
            };
            assertEquals(expected, policy.current(tags, identity, now).stream().map(DisplayTagVO::code).toList());
        }
        assertTrue(policy.current(tags, null, now).isEmpty());
    }

    @Test
    void effectiveBoundaryIsInclusiveAndExpiryExclusiveWithoutLimitingResults() {
        SpuTagDTO future = tag(SpuTagDefinition.SHORT_VIDEO);
        future.setEffectiveTime(now.plusSeconds(1));
        SpuTagDTO expired = tag(SpuTagDefinition.CHAIN_EVIDENCE);
        expired.setExpireTime(now);
        SpuTagDTO starts = tag(SpuTagDefinition.NEW_PRODUCT);
        starts.setEffectiveTime(now);
        assertEquals(List.of("HIGH_MARGIN", "HOT_SALE", "NEW_PRODUCT"), policy.current(
                List.of(future, expired, starts, tag(SpuTagDefinition.HOT_SALE), tag(SpuTagDefinition.HIGH_MARGIN),
                        tag(SpuTagDefinition.PLATFORM_RECOMMEND)), Identity.CHANNEL, now)
                .stream().map(DisplayTagVO::code).toList());
    }

    @Test
    void captureRetainsSensitiveTagsAndDeliveryDaysWhileHistoricalUsesCurrentIdentity() {
        SpuTagDTO delivery = tag(SpuTagDefinition.DELIVERY_TIME);
        delivery.setDeliveryDays(2);
        List<DisplayTagVO> snapshot = policy.capture(List.of(delivery, tag(SpuTagDefinition.HIGH_MARGIN)), now);
        assertEquals(2, snapshot.size());
        assertEquals(List.of(new DisplayTagVO("DELIVERY_TIME", 2)),
                policy.historical(snapshot, Identity.MEMBER));
        delivery.setDeliveryDays(3);
        assertEquals(2, snapshot.stream().filter(t -> t.code().equals("DELIVERY_TIME"))
                .findFirst().orElseThrow().deliveryDays());
        assertEquals(2, snapshot.size());
    }

    @Test
    void historicalFactsSurviveCurrentDisableButUnknownCodesStayHidden() {
        DisplayTagVO former = new DisplayTagVO("PLATFORM_RECOMMEND", null);
        assertEquals(List.of(former), policy.historical(List.of(former), Identity.CHANNEL));
        assertTrue(policy.historical(List.of(new DisplayTagVO("UNKNOWN_CODE", null)), Identity.CHANNEL).isEmpty());
    }

    @Test
    void nonDeliveryTagsNeverExposeDeliveryDaysAndInvalidDaysStayHidden() {
        SpuTagDTO newProduct = tag(SpuTagDefinition.NEW_PRODUCT);
        newProduct.setDeliveryDays(5);
        SpuTagDTO invalidDelivery = tag(SpuTagDefinition.DELIVERY_TIME);
        invalidDelivery.setDeliveryDays(0);
        assertEquals(List.of(new DisplayTagVO("NEW_PRODUCT", null)),
                policy.capture(List.of(newProduct, invalidDelivery), now));
        assertEquals(List.of(new DisplayTagVO("DELIVERY_TIME", null)),
                policy.capture(List.of(tag(SpuTagDefinition.DELIVERY_TIME)), now));
    }

    private SpuTagDTO tag(SpuTagDefinition definition) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(10001L);
        tag.setTagCode(definition);
        return tag;
    }
}
