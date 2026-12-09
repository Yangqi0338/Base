package com.newzkl.platform.base.biz.store.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.facade.FacadePageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道商已选 SPU 分页查询入参
 *
 * @author KC
 */
@Data
public class ChannelSelectedSpuRpcQuery extends FacadePageQuery {

    /**
     * 渠道商账号ID
     */
    private Long channelId;

    /**
     * SPU ID 集合
     */
    private List<Long> spuIdList;

    /**
     * 选品名称
     */
    private String name;

    /**
     * 平台商品上下架状态
     *
     * <p>仅 0 上架 / 1 下架</p>
     */
    private StoreGoodsEnum.State state;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 市场ID
     */
    private Long marketId;
}
