package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 持久化标签查询请求
 */
@Data
public class GoodsTagPersistedRpcQuery implements Serializable {
    /**
     * 稳定标签编码
     */
    private List<String> tagCodes;
}
