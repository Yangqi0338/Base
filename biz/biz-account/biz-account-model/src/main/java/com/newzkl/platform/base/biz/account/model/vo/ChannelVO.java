package com.newzkl.platform.base.biz.account.model.vo;

import cn.hutool.core.lang.Opt;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 渠道商
 *
 * <p>本 VO 是 {@code GET /user/channel/channel} 出参, 调用方 yys-admin。</p>
 *
 * @author fang
 */
@Data
public class ChannelVO extends BaseRes {

    /**
     * 角色ID
     */
    private AccountEnum.Identity identity;
    /**
     * 状态 (查询)
     */
    private ChannelEnum.State state;
    /**
     * 登录名称(手机号) (查询)
     */
    private String username;
    /**
     * 渠道商名称 (查询) channel_name
     */
    private String name;
    /**
     * 头像
     */
    private String headImg;
    /**
     * 企业信息
     */
    private String companyInfo;
    /**
     * 审批状态 (0,"待用户提交";1,"待审核";2,"通过",3,"未通过")
     */
    private AuditEnum.State auditState;
    /**
     * 审批拒绝原因
     */
    private String auditRefuseReason;
    /**
     * 服务费配置
     */
    private String serviceFeeConfigVO;
    /**
     * 营业执照
     */
    private String license;
    /**
     * 数字门店权限 0 无 1 有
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
     * 店铺地址，省CODE, 6位
     */
    private Integer shipProvinceCode;
    /**
     * 店铺地址，市CODE, 6位
     */
    private Integer shipCityCode;
    /**
     * 店铺地址，区CODE, 6位
     */
    private Integer shipAreaCode;
    /**
     * 联系人名称
     */
    private String contactsName;
    /**
     * 店铺名称
     */
    private String storeName;
    /**
     * 总订单笔数
     */
    private Integer totalOrderNumber;
    /**
     * 总售后笔数
     */
    private Integer totalRefundNumber;
    /**
     * 总售后金额
     */
    private Money totalRefundAmount;
    /**
     * 联表:邀请码
     */
    private String yqm;
    /**
     * 联表:真实姓名
     *
     * <p>⚠️ 契约改名: 旧字段名是 <b>{@code realname}</b>(全小写), 本仓改为驼峰 {@code realName}。
     * 2026-07-30 用户裁决: <b>后端不做兼容映射, 由前端改字段名</b>。
     * 已知待改调用方 —— {@code yys-admin/src/views/user/channelDetails.vue}
     * (:11 :78 :117 :123 :127 模板渲染, <b>:266 有 {@code result.realname.replace(...)},
     * 不改会抛 TypeError 整页白屏</b>)</p>
     */
    private String realName;
    /**
     * 联表:角色ID集合
     */
    private String roleIdList;
    /**
     * 联表:数字门店地址
     */
    private String storeUrl;
    /**
     * 联表:采购金类型 0 自营 1 合作
     */
    private Integer balanceType;
    /**
     * 渠道商贡献金额
     */
    private Money earningContribute;
    /**
     * 联系方式
     */
    private String contactsWay;
    /**
     * 连表: 三方账户权限
     */
    private String tripartiteAccountPermission;
}