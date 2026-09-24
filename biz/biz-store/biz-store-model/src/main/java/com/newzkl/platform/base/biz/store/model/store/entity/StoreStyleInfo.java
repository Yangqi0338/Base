package com.newzkl.platform.base.biz.store.model.store.entity;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;

/**
* 门店
* @author fang
*/
@Data
public class StoreStyleInfo extends BaseDTO {

    /**
     * 样式内容
     */
    private String styleContent;

    /**
     * 商品id集合
     */
    private String goodsIdListStr;

    /**
     * 预览图
     */
    private String previewImage;

    /**
     * 样式名称
     */
    private String styleName;
}