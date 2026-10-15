package com.newzkl.platform.base.biz.sys.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 字典按业务键查询入参
 *
 * @author KC
 */
@Data
public class DictRpcQuery implements Serializable {

    /**
     * 字典业务键
     *
     * @ext 取 DictEnum.Key 写死码值
     */
    private Long code;

    /**
     * 按业务键构造查询入参
     *
     * @param code 字典业务键
     * @return 查询入参
     */
    public static DictRpcQuery of(Long code) {
        DictRpcQuery query = new DictRpcQuery();
        query.setCode(code);
        return query;
    }
}
