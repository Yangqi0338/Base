package com.newzkl.platform.base.biz.goods.model.goods.res.spu;

import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.Data;

/**
 * SPU 状态数量统计出参
 */
@Data
public class SpuStateCountRes {

    /**
     * SPU 销售状态
     */
    private SpuEnum.State state;

    /**
     * 当前账号下该状态的 SPU 数量
     */
    private Long count;
}
