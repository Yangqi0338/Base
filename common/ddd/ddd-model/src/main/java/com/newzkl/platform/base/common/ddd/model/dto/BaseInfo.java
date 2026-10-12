package com.newzkl.platform.base.common.ddd.model.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 基础简要信息
 *
 * <p>仅承载对象主键，供列表附属信息复用</p>
 */
@Data
public class BaseInfo implements Serializable {

    /**
     * 主键
     */
    private Long id;
}
