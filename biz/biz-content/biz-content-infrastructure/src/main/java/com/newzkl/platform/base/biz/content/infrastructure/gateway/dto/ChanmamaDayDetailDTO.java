package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.List;

/**
 * 蝉妈妈单日热点详情响应
 *
 * @author KC
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChanmamaDayDetailDTO {

    /**
     * 热点列表
     */
    private List<ChanmamaHotspotDTO> hotspots;

    /**
     * 是否 B 端标记
     */
    private Integer isBi;

    /**
     * 是否 C 端标记
     */
    private Integer isCy;

    /**
     * 响应是否加密
     */
    private Boolean isEncrypt;
}
