package com.newzkl.platform.base.biz.store.model.req;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author niu
 * @description: 商品状态更新
 * @date 2024/4/2 11:22
 */
@Data
public class GoodsStateAlterReq {

    /**
     * 商品id (单条上下架)
     *
     * <p>取值为铺货表商品级记录的 {@code goods_id}, 前端单条上下架传此字段;
     * 与批量入参 {@link #idList} 互斥, 两者都不传视为非法入参</p>
     */
    private Long goodsId;

    /**
     * 铺货记录主键集合 (批量上下架)
     *
     * <p>前端铺货列表批量上下架传此字段(列表行主键即铺货记录主键), 一次条件更新覆盖多行;
     * 更新条件强制带 {@code channel_id} 与逻辑删除位, 他人名下记录视同不存在;
     * 与单条入参 {@link #goodsId} 同时传入时以本字段为准</p>
     */
    private List<Long> idList;

    /**
     * 更新商品状态
     *
     * <p>取值与 {@code StoreGoodsEnum.State} 的 code 一致(前端 {@code DISTRIBUTION_GOODS_STATE} 同值):
     * 0 上架, 1 下架; 平台下架、待上架、平台门店下架等改用子状态表达, 不再作为入参.
     * 非法码显式报错, 不做静默忽略</p>
     */
    private Integer state;

    /**
     * 门店id 不传默认更新所有门店
     */
    private Long storeId;

    /**
     * 渠道商id 前端不需传
     */
    private Long channelId;

    /**
     * 上架时间 前端不需传
     */
    private LocalDateTime upTime;

}
