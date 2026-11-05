package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

import java.io.Serializable;
import java.util.List;

/**
 * @author muc_fang
 * @Description: 选品列表参数
 * @date 2024/1/1718:49
 */
@Data
public class SelectListApiReq extends PageQuery {
    /**
     * SPU_ID集合:不传可查询所有选品
     */
    private List<Long> spuIdList;
    /**
     * SPU名称:模糊查询
     */
    private String spuName;
    /**
     * 商品上下架状态
     */
    private StoreGoodsEnum.State spuState;
    /**
     * 分类ID
     */
    private Long categoryId;
    /**
     * 市场id
     */
    private Long marketId;
}
