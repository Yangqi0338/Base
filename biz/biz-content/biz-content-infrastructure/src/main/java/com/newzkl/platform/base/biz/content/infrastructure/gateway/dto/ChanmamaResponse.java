package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import lombok.Data;

/**
 * 蝉妈妈通用响应壳
 *
 * @param <T> 业务数据类型
 * @author KC
 */
@Data
public class ChanmamaResponse<T> {

    /**
     * 业务错误码
     */
    private Integer errCode;

    /**
     * 业务错误信息
     */
    private String errMsg;

    /**
     * 请求标识
     */
    private String rid;

    /**
     * 业务数据
     */
    private T data;
}
