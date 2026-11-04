package com.newzkl.platform.base.biz.content.model.res;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 营销单日热点详情
 *
 * @author KC
 */
@Data
public class MarketingDayDetailRes implements Serializable {

    /**
     * 热点列表
     * @ext 上游固定返回 10 条
     */
    private List<MarketingHotspotRes> hotspots;
}
