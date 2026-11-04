package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.newzkl.platform.base.biz.content.model.res.MarketingHotspotInfo;
import com.newzkl.platform.base.biz.content.model.res.MarketingTrendPointInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.handler.JsonColumnObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 营销 JSON 列枚举回读回归
 *
 * @author KC
 */
class MarketingInfoJsonTest {

    /**
     * DB JSON 列映射器
     */
    private final JsonColumnObjectMapper objectMapper = new JsonColumnObjectMapper();

    @Test
    void readsBackHotspotEnums() throws Exception {
        MarketingHotspotInfo hotspot = new MarketingHotspotInfo();
        hotspot.setTitle("双12");
        hotspot.setRecommend(CommonEnum.YesOrNo.YES);
        hotspot.setPlatformHot(CommonEnum.YesOrNo.NO);

        String json = objectMapper.writeValueAsString(List.of(hotspot));
        List<MarketingHotspotInfo> result = objectMapper.readValue(json,
                new TypeReference<List<MarketingHotspotInfo>>() {
                });

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRecommend()).isEqualTo(CommonEnum.YesOrNo.YES);
        assertThat(result.get(0).getPlatformHot()).isEqualTo(CommonEnum.YesOrNo.NO);
    }

    @Test
    void readsBackTrendDate() throws Exception {
        MarketingTrendPointInfo point = new MarketingTrendPointInfo();
        point.setDate(LocalDate.of(2025, 12, 19));
        point.setAwemeCount(25890L);

        String json = objectMapper.writeValueAsString(List.of(point));
        List<MarketingTrendPointInfo> result = objectMapper.readValue(json,
                new TypeReference<List<MarketingTrendPointInfo>>() {
                });

        assertThat(result.get(0).getDate()).isEqualTo(LocalDate.of(2025, 12, 19));
        assertThat(result.get(0).getAwemeCount()).isEqualTo(25890L);
    }
}
