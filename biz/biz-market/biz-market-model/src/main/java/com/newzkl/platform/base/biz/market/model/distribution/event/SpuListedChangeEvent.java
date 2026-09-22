package com.newzkl.platform.base.biz.market.model.distribution.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 铺货上架可见性变更事件
 *
 * <p>上架 / 下架 / 平台强制下架 / 取消选品 / 删除 / 恢复后投递, 只携带商品 ID,
 * 不携带变更后的可见性结论: 单次变更无法判断该商品是否还有其它门店在架,
 * 由订阅方反查真实状态决定</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SpuListedChangeEvent implements Serializable {

    /**
     * 商品ID列表
     * @ext 单条消息每批不超过 200 个
     */
    private List<Long> spuIdList;

    /**
     * 业务真实发生时间(由生产方携带)
     */
    private LocalDateTime occurredAt;
}