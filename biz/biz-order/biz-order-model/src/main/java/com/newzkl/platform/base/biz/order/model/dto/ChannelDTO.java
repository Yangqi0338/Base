package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商
 *
 * <p>迁移: 跨域 user 结构 {@code com.zkl.scm.user.model.account.res.ChannelRes}
 * 降级为 order 本地 DTO。</p>
 *
 * @author KC
 */
@Data
public class ChannelDTO extends BaseDTO {
    /** 状态 (查询)。 */
    private AccountEnum.State state;
    /** 登录名称(手机号) (查询)。 */
    private String username;
    /** 渠道商名称 (查询) channel_name。 */
    private String name;
    /** 头像。 */
    private String headImg;
    /** 企业信息。 */
    private String companyInfo;
    /** 审批状态。 */
    private AuditEnum.State auditState;
    /** 审批拒绝原因。 */
    private String auditRefuseReason;
    /** 服务费配置。 */
    private String serviceFeeConfigVO;
    /** 营业执照。 */
    private String license;
    /** 数字门店权限。 */
    private CommonEnum.YesOrNo storePermission;
    /** 店铺地址，省CODE, 6位。 */
    private Integer shipProvinceCode;
    /** 店铺地址，市CODE, 6位。 */
    private Integer shipCityCode;
    /** 店铺地址，区CODE, 6位。 */
    private Integer shipAreaCode;
    /** 联系人名称。 */
    private String contactsName;
    /** 店铺名称。 */
    private String storeName;
    /** 总订单笔数。 */
    private Integer totalOrderNumber;
    /** 总售后笔数。 */
    private Integer totalRefundNumber;
    /** 总售后金额。 */
    private Money totalRefundAmount;
    /** 贡献金额。 */
    private Money contributeAmount;
    /** 层级贡献金额。 */
    private String contributeAmountStr;
    /** 联系方式。 */
    private String contactsWay;
    /** 渠道商类型。 */
    private String channelType;

    /** 初始化。 */
    public void init() {

    }
}
