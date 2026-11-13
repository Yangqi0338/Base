package com.newzkl.platform.base.biz.goods.facade.model;

import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 可信订单标签采集
 */
@Data
public class GoodsTagCaptureRpcQuery implements Serializable {
    /**
     * 平台原始商品主键
     */
    private List<Long> spuIds;
}
