package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

import java.util.List;

/**
 * 蝉妈妈单日趋势响应
 *
 * @author KC
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChanmamaDayTrendDTO {

    /**
     * 当前周期趋势
     */
    private List<ChanmamaTrendPointDTO> trends;

    /**
     * 去年同期趋势
     */
    private List<ChanmamaTrendPointDTO> lastYearTrends;

    /**
     * 响应是否加密
     */
    private Boolean isEncrypt;
}
