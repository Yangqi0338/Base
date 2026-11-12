package com.newzkl.platform.base.biz.finance.model.purse.vo;

import lombok.Data;

/**
 * 三方账户开户资料扩展
 *
 * <p>与 {@code commit_info}(提交给三方的整份资料) 隔离: 本对象只放影像资料地址,
 * 出入参经 {@code @JsonUnwrapped} 平展为顶层字段, 前端不感知嵌套</p>
 */
@Data
public class ThirdPartyPurseExt {

    /**
     * 营业执照照片地址
     */
    private String licensePhotoUrl;

    /**
     * 账号人证件正面照片地址
     */
    private String accountCertFrontUrl;

    /**
     * 账号人证件反面照片地址
     */
    private String accountCertBackUrl;

    /**
     * 法人证件正面照片地址(企业开户才有)
     */
    private String legalCertFrontUrl;

    /**
     * 法人证件反面照片地址(企业开户才有)
     */
    private String legalCertBackUrl;
}
