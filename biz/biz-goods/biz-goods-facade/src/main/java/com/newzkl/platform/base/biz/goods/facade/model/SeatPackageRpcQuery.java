package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 席位套餐查询入参
 *
 * @author KC
 */
@Data
public class SeatPackageRpcQuery implements Serializable {

    /**
     * 席位套餐ID
     *
     * @ext 为空返回 null
     */
    private Long seatPackageId;

    /**
     * 按席位套餐ID构造
     *
     * @param seatPackageId 席位套餐ID
     * @return 查询入参
     */
    public static SeatPackageRpcQuery of(Long seatPackageId) {
        SeatPackageRpcQuery query = new SeatPackageRpcQuery();
        query.setSeatPackageId(seatPackageId);
        return query;
    }
}
