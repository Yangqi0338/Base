package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.Data;

/**
 * 渠道商
 *
 * @author fang
 */
@Data
@TableName(autoResultMap = true)
public class ChannelDO extends BaseDO {
    /**
     * 名称
     * @ext 账号真实姓名
     */
    protected String name;
    /**
     * 状态
     */
    protected ChannelEnum.State state;
    /**
     * 企业信息
     */
    protected String companyInfo;
    /**
     * 审批拒绝原因
     */
    protected String auditRefuseReason;
    /**
     * 平台服务费
     */
    @TableField(exist = false)
    protected String platformNowValue;
    /**
     * 数字门店权限
     */
    protected CommonEnum.YesOrNo storePermission;
    /**
     * 店铺地址, 省 CODE, 6 位
     */
    protected Integer shipProvinceCode;
    /**
     * 店铺地址, 市 CODE, 6 位
     */
    protected Integer shipCityCode;
    /**
     * 店铺地址, 区 CODE, 6 位
     */
    protected Integer shipAreaCode;
    /**
     * 联系方式
     */
    protected String contactsWay;
    /**
     * 联系人名称
     */
    protected String contactsName;
    /**
     * 店铺名称
     */
    protected String storeName;
    /**
     * 微信 openId
     */
    protected String openId;
    /**
     * 微信 unionId
     */
    protected String unionId;
}