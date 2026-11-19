package com.newzkl.platform.base.biz.content.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 素材审核跨域命令
 *
 * @author KC
 */
@Data
public class MaterialAuditReq implements Serializable {

    /**
     * 供应商账号
     */
    private Long accountId;

    /**
     * 素材主键
     */
    private Long materialId;

    /**
     * 素材业务号
     */
    private String materialNo;

    /**
     * 商品主键
     */
    private Long spuId;

    /**
     * 拒绝原因
     */
    private String reason;
}
