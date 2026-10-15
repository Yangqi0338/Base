package com.newzkl.platform.base.biz.sys.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 字典按业务键写入入参
 *
 * @author KC
 */
@Data
public class DictRpcReq implements Serializable {

    /**
     * 字典业务键
     *
     * @ext 取 DictEnum.Key 写死码值; 已存在同键记录时覆盖其值
     */
    private Long code;

    /**
     * 字典值
     */
    private String value;

    /**
     * 按业务键与字典值构造写入入参
     *
     * @param code  字典业务键
     * @param value 字典值
     * @return 写入入参
     */
    public static DictRpcReq of(Long code, String value) {
        DictRpcReq req = new DictRpcReq();
        req.setCode(code);
        req.setValue(value);
        return req;
    }
}
