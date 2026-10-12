package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店基础信息 RPC 出参
 *
 * <p>对等旧 {@code com.zkl.scm.terminal.interfaces.rpc.model.vo.StoreRPCVO} 的精简版,
 * 供跨域富化门店名/门头(集市列表、订单详情等)。</p>
 *
 * @author KC
 */
@Data
public class StoreInfoRpcVO implements Serializable {

    /**
     * 门店ID
     */
    private Long id;

    /**
     * 门店名称
     */
    private String name;

    /**
     * 门店LOGO
     */
    private String logo;

    /**
     * 已发布样式编码
     */
    private String styleCode;
}
