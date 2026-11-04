package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 蝉妈妈单日查询参数
 *
 * @author KC
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChanmamaDayQueryDTO {

    /**
     * 节点日期
     * @ext 格式 yyyy-MM-dd
     */
    private String day;

    /**
     * 节点标题
     */
    private String title;

    /**
     * 节点类型
     */
    private Integer festivalType;
}
