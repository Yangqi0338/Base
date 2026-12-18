package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * SPU 审核拒绝入参
 *
 * @author KC
 */
@Data
public class SpuAuditRefuseRpcReq implements Serializable {

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 拒绝原因
     */
    private String reason;
}
