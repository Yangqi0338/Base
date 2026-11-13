package com.newzkl.platform.base.biz.goods.domain.spu.tag.rule;

import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagContext;
import com.newzkl.platform.base.common.ddd.model.tag.GoodsTagRule;
import org.springframework.stereotype.Component;

/**
 * 短视频标签规则
 *
 * <p>商品存在短视频素材(标记为 1)时输出; 标记为空或 0 不命中</p>
 *
 * @author KC
 */
@Component
public class ShortVideoTagRule implements GoodsTagRule {

    /**
     * 已上传短视频标记
     */
    private static final Integer UPLOADED = 1;

    @Override
    public GoodsTagEnum tag() {
        return GoodsTagEnum.SHORT_VIDEO;
    }

    @Override
    public boolean matches(GoodsTagContext context) {
        return UPLOADED.equals(context.uploadVideoFlag());
    }
}
