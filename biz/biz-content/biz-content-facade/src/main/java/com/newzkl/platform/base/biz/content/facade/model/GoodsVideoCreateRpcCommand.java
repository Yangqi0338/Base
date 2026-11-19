package com.newzkl.platform.base.biz.content.facade.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品视频创建命令
 *
 * @author KC
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsVideoCreateRpcCommand {

    /** 当前账号ID（渠道商） */
    private Long accountId;

    /** 素材ID */
    private Long materialId;

    /** 门店商品记录ID（storeGoodsId） */
    private Long goodsId;

    /**
     * 平台商品ID
     */
    private Long spuId;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /** 视频分类ID（可选） */
    private Long videoCategoryId;
}
