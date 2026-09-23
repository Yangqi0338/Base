package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 钱包科目动账请求
 *
 * <p>跨域钱包动账的通用入参: 出账扣减 / 入账 / 返还入账共用,
 * 动账方向与幂等语义由端口方法承载, 科目与动账类型由调用域按业务指定</p>
 *
 * @author Reach
 */
@Data
public class PurseAlterRpcReq implements Serializable {

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 客户类型
     */
    private PurseEnum.User accountType;

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 动账金额
     */
    private Money amount;

    /**
     * 动账类型
     */
    private PurseEnum.AlterType alterType;

    /**
     * 业务幂等键
     * @ext 落动账记录 joinRecordKey 列; 同键同类型动账仅允许一次, 重复请求被端口层拒绝或幂等跳过
     */
    private String bizNo;

    /**
     * 备注
     * @ext 空时由动账类型文案兜底; 建议携带冻结单价快照与业务说明
     */
    private String remark;
}
