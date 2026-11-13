package com.newzkl.platform.base.biz.goods.domain.spu.tag;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 商品标签上下文装配测试
 *
 * @author KC
 */
@DisplayName("商品标签上下文装配")
class GoodsTagContextAssemblerTest {

    @Test
    @DisplayName("从商品视图映射已具备的事实")
    void fromSpuVO_shouldMapGoodsFacts() {
        SpuVO spuVO = new SpuVO();
        spuVO.setDeliverTimeType(SpuEnum.DeliverTimeType.DAY_LESS_2);
        spuVO.setUploadVideoFlag(1);

        GoodsTagContext context = GoodsTagContextAssembler.fromSpuVO(spuVO);

        assertEquals(SpuEnum.DeliverTimeType.DAY_LESS_2, context.deliverTimeType());
        assertEquals(Integer.valueOf(1), context.uploadVideoFlag());
        assertNull(context.freePost());
        assertNull(context.chainEvidence());
    }
}
