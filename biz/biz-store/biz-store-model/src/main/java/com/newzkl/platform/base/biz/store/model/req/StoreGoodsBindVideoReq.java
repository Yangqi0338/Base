package com.newzkl.platform.base.biz.store.model.req;

import lombok.Data;

/**
 * 门店商品关联营销视频请求
 *
 * @author KC
 */
@Data
public class StoreGoodsBindVideoReq {

    /**
     * 门店商品ID
     */
    private Long storeGoodsId;

    /**
     * 素材ID
     */
    private Long materialId;

    /**
     * 视频分类ID（可选）
     */
    private Long videoCategoryId;
}
