package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 可信标签批量维护请求
 */
@Data
public class GoodsTagMaintainRpcCommand implements Serializable {
    /**
     * 维护项
     */
    private List<GoodsTagMaintainItem> items;
}
