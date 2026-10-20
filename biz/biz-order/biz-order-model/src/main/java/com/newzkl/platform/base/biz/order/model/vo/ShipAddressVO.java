package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 收货地址领域视图对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ShipAddressVO extends BaseRes {

    /**
     * 收货地区, 例如: 辽宁省,沈阳市,铁西区,XXX镇
     */
    private String shipArea;

    /**
     * 收货联系人姓名
     */
    private String shipName;

    /**
     * 收货地址, 如创业路东
     */
    private String shipAddress;

    /**
     * 联系方式
     */
    private Long shipPhone;

    /**
     * 收货邮编
     */
    private String shipZipCode;

    /**
     * 收货地址编码, 省 CODE, 6 位
     */
    private Integer shipProvinceCode;

    /**
     * 收货地址编码, 市 CODE, 6 位
     */
    private Integer shipCityCode;

    /**
     * 收货地址编码, 区 CODE, 6 位
     */
    private Integer shipAreaCode;

    /**
     * 是否默认地址; 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo isDefault;

    /**
     * 角色类型 ID
     */
    private AccountEnum.Identity identity;

    /**
     * 账号 ID
     */
    private Long accountId;
}
