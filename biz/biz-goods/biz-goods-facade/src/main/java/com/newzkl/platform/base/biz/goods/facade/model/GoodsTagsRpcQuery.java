package com.newzkl.platform.base.biz.goods.facade.model;

import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * 商品标签授权查询
 */
@Data
public class GoodsTagsRpcQuery implements Serializable {
    /**
     * 平台原始商品主键
     */
    private List<Long> spuIds;
    /**
     * 服务端确定的有效身份
     */
    private Long identityCode;
}
