package com.newzkl.platform.base.biz.order.model.req.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.util.List;

/**
* 待结算订单信息表
* @author fang
*/
@Data
public class SettleOrderWaitQuery extends BizPageQuery {

    /**
     * SPU ID集合
     */
    private List<Long> spuIdList;
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 结算状态: 0 待结算, 1 已结算; 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo settleState;
    /**
     * sku订单ID
     * @ext 单值, 供 getLw 精确匹配
     */
    private Long skuOrderId;
    /**
     * 结算类型
     * @ext 0 商品 1 运费 2 售后冲正; 单值供 getLw 精确匹配; 无对应枚举, 保留 Integer (参见 deferred D-55)
     */
    private Integer type;
    /**
     * 交易单号
     * @ext 单值, 供 getLw 精确匹配
     */
    private String orderNo;
    private String skuOrderNo;
    /**
     * SKU ID
     * @ext 单值, 供 getLw 精确匹配; 售后阶段判定按订单号 + SKU 定位待结算行
     */
    private Long skuId;
    /**
     * 售后单ID
     * @ext 单值, 供 getLw 精确匹配; 反向结算单按 refundId 幂等查重
     */
    private Long refundId;
    /**
     * 结算类型集合
     * @ext 0 商品 1 运费 2 售后冲正; 集合供 getLw IN 匹配
     */
    private List<Integer> typeList;
    /**
     * 结算单ID
     * @ext 单值, 供 getLw 精确匹配
     */
    private Long settleRecordId;
}
