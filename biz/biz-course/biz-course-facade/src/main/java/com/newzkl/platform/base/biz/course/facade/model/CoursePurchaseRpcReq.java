package com.newzkl.platform.base.biz.course.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 课程购买支付成功回调入参
 *
 * <p>用于写入课程拥有关系并递增购买数</p>
 *
 * @author KC
 */
@Data
public class CoursePurchaseRpcReq implements Serializable {

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 购买人账号ID
     */
    private Long accountId;

    /**
     * 课程编号
     */
    private String courseNo;

    /**
     * 下单用户身份 (取支付单角色字段)
     */
    private AccountEnum.Identity identity;

    /**
     * 构造回调入参
     *
     * @param courseId  课程ID
     * @param accountId 购买人账号ID
     * @param courseNo  课程编号
     * @param identity  下单用户身份
     * @return 课程购买支付成功回调入参
     */
    public static CoursePurchaseRpcReq of(Long courseId, Long accountId, String courseNo, AccountEnum.Identity identity) {
        CoursePurchaseRpcReq req = new CoursePurchaseRpcReq();
        req.setCourseId(courseId);
        req.setAccountId(accountId);
        req.setCourseNo(courseNo);
        req.setIdentity(identity);
        return req;
    }
}
