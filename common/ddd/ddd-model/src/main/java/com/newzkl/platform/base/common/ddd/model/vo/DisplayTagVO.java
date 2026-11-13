package com.newzkl.platform.base.common.ddd.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.soabase.recordbuilder.core.RecordBuilder;
import java.io.Serializable;

/**
 * 对外可见的商品标签
 *
 * @param code 稳定标签编码
 * @param deliveryDays 发货天数，仅发货时效标签使用
 */
@RecordBuilder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DisplayTagVO(String code, Integer deliveryDays) implements Serializable {
}
