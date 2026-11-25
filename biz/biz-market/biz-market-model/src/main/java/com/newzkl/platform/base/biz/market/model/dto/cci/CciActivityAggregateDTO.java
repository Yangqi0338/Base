package com.newzkl.platform.base.biz.market.model.dto.cci;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * CCI 分销活动聚合 (活动 + 奖励配置)
 *
 * <p>缓存载体: RedisEnum.Key.ACTIVITY_CCI_DETAIL 以 JSON 串缓存本聚合, 下单校验与
 * C 端列表的活动可用性判断只命中缓存, 活动保存/状态变更后写后删</p>
 *
 * @author noah
 */
@Data
public class CciActivityAggregateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动主档
     */
    private CciActivityDTO activity;

    /**
     * 奖励配置 (一代际一项, 源自主表 awards JSON 列, generation 0-4)
     */
    private List<CciActivityAwardDTO> awards;

    /**
     * 活动有效商品集
     * @ext 详情接口填充; 缓存聚合不含商品, 反序列化后为 null
     */
    private List<CciActivityGoodsDTO> goods;
}
