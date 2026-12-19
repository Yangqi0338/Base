package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 余额与 CCI币账户用户列表分页查询
 */
@Data
public class PurseUserRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 会员ID
     */
    private Long accountId;

    /**
     * 会员昵称
     */
    private String nickname;

    /**
     * 当前页
     */
    private Integer pageNo;

    /**
     * 每页数量
     */
    private Integer pageSize;
}
