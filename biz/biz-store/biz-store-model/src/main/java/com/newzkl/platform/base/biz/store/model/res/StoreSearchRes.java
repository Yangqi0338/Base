package com.newzkl.platform.base.biz.store.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 门店
 *
 * @author fang
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class StoreSearchRes extends BaseRes {
    /**
     * 门店名称
     */
    private String name;
    /**
     *
     */
    private String logo;

    /**
     * 渠道商ID
     */
    private Long channelId;
    /**
     * 总客户数
     */
    private Integer totalCustomers;

    /**
     * 粉丝数量（门店账户的粉丝）
     */
    private Integer fanNumber;
}