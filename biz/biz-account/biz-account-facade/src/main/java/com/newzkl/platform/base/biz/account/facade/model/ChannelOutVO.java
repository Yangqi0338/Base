package com.newzkl.platform.base.biz.account.facade.model;


import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

/**
 * 渠道商
 * @author fang
 */
@Data
public class ChannelOutVO extends BaseRes {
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
      * 适配
      */
     private String channelName;
    /**
     * 门店权限
     */
     private CommonEnum.YesOrNo storePermission;

     public String getChannelName(){
          return this.name;
     }
}