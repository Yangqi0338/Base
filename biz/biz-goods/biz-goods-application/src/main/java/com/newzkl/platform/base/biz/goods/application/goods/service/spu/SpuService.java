package com.newzkl.platform.base.biz.goods.application.goods.service.spu;


import com.newzkl.platform.base.biz.goods.model.goods.req.spu.PalletSelectCommand;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/11/317:50
 */
public interface SpuService {
    /**
     * 货盘选择商品
     */
    Long palletSelectGoods(PalletSelectCommand command);

    SpuVO spuVO(Long spuId, boolean needExtraInfo);
}
