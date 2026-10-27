package com.newzkl.platform.base.biz.goods.application.goods.service.goods;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;

/**
 * 商品查询应用服务
 *
 * @author muc_fang
 */
public interface GoodsQueryService {

    /**
     * 查询 spu 详情
     *
     * @param spuId spu 主键
     * @return spu 视图对象
     */
    default SpuVO spuVO(Long spuId) {
        return spuVO(spuId, false);
    }

    /**
     * 查询 spu 详情
     *
     * @param spuId         spu 主键
     * @param needExtraInfo 是否需要额外信息
     * @return spu 视图对象
     */
    SpuVO spuVO(Long spuId, Boolean needExtraInfo);
}
