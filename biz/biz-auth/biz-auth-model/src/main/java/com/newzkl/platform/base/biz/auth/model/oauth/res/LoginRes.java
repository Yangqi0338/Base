package com.newzkl.platform.base.biz.auth.model.oauth.res;


import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 登录响应结果
 *
 * @author muc_fang
 * @date 
 */
@Data
public class LoginRes {
    /**
     * 账号信息
     */
    private LoginAccountRes accountVO;
    /**
     * Token
     */
    private String token;
    /**
     * 客户端
     */
    private List<AccountEnum.Client> client;
    /**
     * 角色
     */
    private AccountEnum.Identity identity;
    /**
     * 供应商状态
     *
     * <p>仅当登录端为 {@link AccountEnum.Client#SUPPLIER} 时填充, 前端据此判断:
     * INIT(未开通) 跳转供应商角色申请页填写公司法人信息, 提交后转 AUDITING(审核申请中)</p>
     */
    private SupplierEnum.State supplierState;
    /**
     * 供应商保证金缴纳审核状态
     *
     * <p>非强制业务态, 仅供应商端登录时随 supplierState 一并回填</p>
     */
    private AuditEnum.State promisePayAuditState;
    /**
     * 服务套餐状态
     *
     * <p>仅供应商端回填, NONE=未开通, ACTIVE=已开通; 未开通时前端跳转套餐购买页</p>
     */
    private EntitlementEnum.ServicePackageState servicePackageState;
    /**
     * 服务套餐等级值
     */
    private Integer servicePackageLevel;
    /**
     * 服务套餐等级名称
     */
    private String servicePackageLevelName;
    /**
     * 服务套餐名称
     */
    private String servicePackagePackageName;
    /**
     * 服务套餐到期时间
     */
    private LocalDateTime servicePackageExpireTime;
}
