package com.newzkl.platform.base.biz.goods.domain.spu.tag.rule;

import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagContext;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagRule;
import org.springframework.stereotype.Component;

/**
 * 48小时发货标签规则
 *
 * <p>发货时效精确命中 48 小时内发货时输出; 其它时效或为空不命中</p>
 *
 * @author KC
 */
@Component
public class DeliverWithin48hTagRule implements GoodsTagRule {

    @Override
    public GoodsTagEnum tag() {
        return GoodsTagEnum.DELIVER_WITHIN_48H;
    }

    @Override
    public boolean matches(GoodsTagContext context) {
        return SpuEnum.DeliverTimeType.DAY_LESS_2 == context.deliverTimeType() || SpuEnum.DeliverTimeType.DAY_LESS_1 == context.deliverTimeType();
    }
}
