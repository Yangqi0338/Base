package com.newzkl.platform.base.biz.order.model.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 收货地址写入入参
 *
 * <p>{@code accountId} / {@code roleId} 由领域层按当前登录态回填, 前端传值不生效。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ShipAddressReq extends BaseReq {

    /**
     * 收货地区
     * @ext 例如 辽宁省,沈阳市,铁西区,XXX镇; 三级与四级地址均可下单
     */
    private String shipArea;

    /**
     * 收货联系人姓名
     */
    private String shipName;

    /**
     * 收货地址
     * @ext 如创业路东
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
     * 收货省编码
     * @ext 省 CODE, 6 位
     */
    private Integer shipProvinceCode;

    /**
     * 收货市编码
     * @ext 市 CODE, 6 位
     */
    private Integer shipCityCode;

    /**
     * 收货区编码
     * @ext 区 CODE, 6 位
     */
    private Integer shipAreaCode;

    /**
     * 是否默认地址; 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo isDefault;

    /**
     * 角色类型 ID (领域层按登录态回填)
     */
    private AccountEnum.Identity identity;

    /**
     * 账号 ID (领域层按登录态回填)
     */
    private Long accountId;
}
