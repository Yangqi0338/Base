package com.newzkl.platform.base.biz.store.model.req;


import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsInfo;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 修改商品数据
 */
@Data
public class DistributionsUpdateReq {

    /**
     * id
     */
    private Long id;

    /**
     * 状态
     *
     * <p>仅 0 上架 / 1 下架; 下架原因由服务端按渠道商操作落为「渠道商自行下架」</p>
     */
    private StoreGoodsEnum.State goodsState;

    /**
     * 商品信息
     */
    private StoreGoodsInfo goodsInfo;

    /**
     * 零售价
     */
    private Money sellPrice;

    /**
     * 营销视频素材ID（可选）
     */
    private Long materialId;

    /**
     * 视频分类ID（可选）
     */
    private Long videoCategoryId;

}