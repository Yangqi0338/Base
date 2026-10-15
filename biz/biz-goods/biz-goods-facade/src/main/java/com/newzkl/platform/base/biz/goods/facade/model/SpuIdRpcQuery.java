package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * SPU 主键批量查询入参
 *
 * @author KC
 */
@Data
public class SpuIdRpcQuery implements Serializable {

    /**
     * SPU 主键列表
     *
     * @ext 为空返回空列表
     */
    private List<Long> spuIdList;

    /**
     * 按 SPU 主键列表构造
     *
     * @param spuIdList SPU 主键列表
     * @return 查询入参
     */
    public static SpuIdRpcQuery of(List<Long> spuIdList) {
        SpuIdRpcQuery query = new SpuIdRpcQuery();
        query.setSpuIdList(spuIdList);
        return query;
    }
}
