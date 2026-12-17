package com.newzkl.platform.base.biz.order.facade.model.order;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 会员已购铺货行 RPC 查询
 *
 * <p>按会员账号查当前持有的有效订单覆盖的铺货行, 活动商品卡「是否买过」角标用</p>
 *
 * @author noah
 */
@Data
public class PurchasedStoreGoodsRpcQuery implements Serializable {

    /**
     * 会员账号ID
     */
    private Long accountId;

    /**
     * 铺货 SPU 行 ID 集合
     */
    private List<Long> storeGoodsIdList;

    /**
     * 构造会员已购铺货行 RPC 查询
     *
     * @param accountId        会员账号ID
     * @param storeGoodsIdList 铺货 SPU 行 ID 集合
     * @return 会员已购铺货行 RPC 查询
     */
    public static PurchasedStoreGoodsRpcQuery of(Long accountId, List<Long> storeGoodsIdList) {
        PurchasedStoreGoodsRpcQuery param = new PurchasedStoreGoodsRpcQuery();
        param.setAccountId(accountId);
        param.setStoreGoodsIdList(storeGoodsIdList);
        return param;
    }
}
