package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 查入会礼包商品入参
 *
 * @author KC
 */
@Data
public class PackGoodsRpcQuery implements Serializable {

    /**
     * 礼包类型
     *
     * @ext 按身份区分礼包
     */
    private AccountEnum.Identity type;

    /**
     * 礼包等级
     */
    private Integer level;

    /**
     * 构造查入会礼包商品入参
     *
     * @param type  礼包类型
     * @param level 礼包等级
     * @return 查询入参
     */
    public static PackGoodsRpcQuery of(AccountEnum.Identity type, Integer level) {
        PackGoodsRpcQuery query = new PackGoodsRpcQuery();
        query.setType(type);
        query.setLevel(level);
        return query;
    }
}
