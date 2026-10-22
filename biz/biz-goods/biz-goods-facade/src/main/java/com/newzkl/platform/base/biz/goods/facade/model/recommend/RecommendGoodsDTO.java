package com.newzkl.platform.base.biz.goods.facade.model.recommend;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 推荐位商品领域模型
 *
 * <p>推荐位与商品的关联关系, 供仓储层收发。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendGoodsDTO extends BaseDTO {

    /**
     * 渠道商账号ID
     */
    private Long accountId;

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 推荐位类型
     */
    private RecommendEnum.Type type;

    /**
     * 商品SPU ID
     */
    private Long spuId;

    /**
     * 排序号(0起, 越小越靠前)
     */
    private Integer sort;
}
