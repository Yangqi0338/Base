package com.newzkl.platform.base.biz.sys.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 行政区域列表查询入参
 *
 * @author KC
 */
@Data
public class RegionRpcQuery implements Serializable {

    /**
     * 父区域编码
     *
     * @ext 为 null 时返回全部顶层
     */
    private Integer parentCode;

    /**
     * 是否平铺返回
     *
     * @ext 缺省 false
     */
    private boolean flatten;

    /**
     * 按父编码与平铺标识构造查询入参
     *
     * @param parentCode 父区域编码
     * @param flatten    是否平铺返回
     * @return 查询入参
     */
    public static RegionRpcQuery of(Integer parentCode, boolean flatten) {
        RegionRpcQuery query = new RegionRpcQuery();
        query.setParentCode(parentCode);
        query.setFlatten(flatten);
        return query;
    }
}
