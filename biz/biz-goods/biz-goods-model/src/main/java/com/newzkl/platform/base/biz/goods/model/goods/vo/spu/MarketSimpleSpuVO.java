package com.newzkl.platform.base.biz.goods.model.goods.vo.spu;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 市场全量商品简化视图对象
 *
 * <p>继承 {@code SpuSimpleVO} 的 code / name / img, 另附是否已铺货标识。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MarketSimpleSpuVO extends SpuSimpleVO {
    /**
     * 当前访问者有权查看的商品标签
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<DisplayTagVO> tags = List.of();

    /**
     * 是否已铺货
     */
    private Boolean choose = false;
}
