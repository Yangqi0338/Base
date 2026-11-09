package com.newzkl.platform.base.biz.account.model.req;

import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 渠道商保存请求（兼容新增和修改）
 *
 * <p>id 为 null 时为新增，id 有值时为修改。
 * 新增时需要 phone、nickname、roleIdList；修改时这些字段可选。</p>
 *
 * @author fang
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ChannelReq extends ChannelRegisterReq {
    /**
     * 渠道商名称 (查询)
     * @ext 渠道名称
     */
    private String name;
    /**
     * 审批状态
     */
    private AuditEnum.State auditState;
    /**
     * 营业执照
     */
    private String license;

    /**
     * 发货省编码
     */
    private Integer shipProvinceCode;

    /**
     * 发货市编码
     */
    private Integer shipCityCode;

    /**
     * 发货区编码
     */
    private Integer shipAreaCode;

    /**
     * 企业信息
     */
    private String companyInfo;

    /**
     * 店铺权限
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
     * 联系人姓名
     */
    private String contactsName;

    /**
     * 店铺名称
     */
    private String storeName;

    /**
     * 联系人方式
     */
    private String contactsWay;

    /**
     * 门店类型
     */
    private Long storeType;

    /**
     * 门店地址
     */
    private String storeAddress;

}
