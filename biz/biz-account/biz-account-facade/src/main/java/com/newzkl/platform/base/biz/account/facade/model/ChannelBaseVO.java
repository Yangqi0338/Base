package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

@Data
public class ChannelBaseVO extends BaseRes implements java.io.Serializable {

    /**
     * 渠道商名称
     */
    private String name;
    /**
     * 入驻状态 (APPLY 申请中 / IN 已入驻 / OPEN 已开通)
     */
    private ChannelEnum.State state;
    /**
     * 企业信息
     */
    private String companyInfo;
    /**
     * 审批拒绝原因
     */
    private String auditRefuseReason;
    /**
     * 数字门店权限
     */
    private CommonEnum.YesOrNo storePermission;
    /**
     * 微信 openId
     */
    private String openId;
    /**
     * 微信 unionId
     */
    private String unionId;
    /**
     * 店铺地址, 省 CODE, 6 位
     */
    private Integer shipProvinceCode;
    /**
     * 店铺地址, 市 CODE, 6 位
     */
    private Integer shipCityCode;
    /**
     * 店铺地址, 区 CODE, 6 位
     */
    private Integer shipAreaCode;
    /**
     * 联系方式
     */
    private String contactsWay;
    /**
     * 联系人名称
     */
    private String contactsName;
    /**
     * 店铺名称
     */
    private String storeName;
}
