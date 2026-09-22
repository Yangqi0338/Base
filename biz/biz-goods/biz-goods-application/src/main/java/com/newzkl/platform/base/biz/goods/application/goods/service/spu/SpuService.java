package com.newzkl.platform.base.biz.goods.application.goods.service.spu;


import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/11/317:50
 */
public interface SpuService {
    /**
     * 外部供应链商品同步
     * @param spuDTO
     */
    void outGoodsSync(SpuDTO spuDTO);

    /**
     * 货盘选择商品
     */
    Long palletSelectGoods(SpuVO spuVO);

    SpuVO spuVO(Long spuId, boolean needExtraInfo);
}
