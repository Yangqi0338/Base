package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 素材文件回读查询入参
 *
 * <p>跨域调用方按素材地址发起平台存储域归属校验与对象信息回读</p>
 *
 * @author KC
 */
@Data
public class MaterialFileRpcQuery implements Serializable {

    /**
     * 素材地址
     */
    @NotBlank(message = "素材地址不能为空")
    private String url;

    /**
     * 按素材地址构造查询入参
     *
     * @param url 素材地址
     * @return 素材文件回读查询入参
     */
    public static MaterialFileRpcQuery of(String url) {
        MaterialFileRpcQuery query = new MaterialFileRpcQuery();
        query.setUrl(url);
        return query;
    }
}
