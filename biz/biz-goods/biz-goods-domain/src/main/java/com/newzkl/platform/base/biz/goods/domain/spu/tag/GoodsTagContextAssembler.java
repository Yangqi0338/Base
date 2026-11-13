package com.newzkl.platform.base.biz.goods.domain.spu.tag;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagContext;

/**
 * 商品标签上下文装配器
 *
 * <p>负责把商品视图转换为标签判断上下文; 跨域事实接入时在此批量补全, 规则层不做远程查询</p>
 *
 * @author KC
 */
public final class GoodsTagContextAssembler {

    private GoodsTagContextAssembler() {
    }

    /**
     * 由商品视图构建上下文
     *
     * @param spuVO 商品视图
     * @return 标签判断上下文
     */
    public static GoodsTagContext fromSpuVO(SpuVO spuVO) {
        return GoodsTagContext.builder()
                .deliverTimeType(spuVO.getDeliverTimeType())
                .uploadVideoFlag(spuVO.getUploadVideoFlag())
                .build();
    }
}
