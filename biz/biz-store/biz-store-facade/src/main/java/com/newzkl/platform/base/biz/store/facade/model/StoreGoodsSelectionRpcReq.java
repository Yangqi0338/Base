package com.newzkl.platform.base.biz.store.facade.model;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道商选品请求
 *
 * @author KC
 */
@Data
public class StoreGoodsSelectionRpcReq implements Serializable {

    /**
     * 渠道商账号 ID
     */
    @NotNull
    private Long channelId;

    /**
     * 待选商品 SPU ID
     */
    @NotEmpty
    private List<Long> spuIdList;
}
