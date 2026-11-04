package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 蝉妈妈趋势点响应
 *
 * @author KC
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChanmamaTrendPointDTO {

    /**
     * 趋势时间
     * @ext 秒级时间戳
     */
    private Long timestamp;

    /**
     * 相关视频数
     */
    private Long awemeCount;
}
