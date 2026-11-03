package com.newzkl.platform.base.biz.content.model.res;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 蝉妈妈单日热点详情
 *
 * @author KC
 */
@Data
public class ChanmamaDayDetailRes implements Serializable {

    /**
     * 热点列表
     * @ext 上游固定返回 10 条
     */
    private List<ChanmamaHotspotRes> hotspots;

    /**
     * 是否 B 端标记
     */
    private Integer isBi;

    /**
     * 是否 C 端标记
     */
    private Integer isCy;
}
