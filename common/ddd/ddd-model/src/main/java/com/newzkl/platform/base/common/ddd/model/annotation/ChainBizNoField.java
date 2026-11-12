package com.newzkl.platform.base.common.ddd.model.annotation;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 区块链存证出参增强注解
 *
 * @author noah
 */
@Target({ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ChainBizNoField {

    /**
     * 存证业务类型
     *
     * @return 业务类型, 决定反查存证记录的 bizType 口径
     */
    BlockchainEnum.BizType bizType();

    /**
     * 存证归属链账户口径
     *
     * @return 账户类型, 编码与 block_evidence.account_type 一致 (存证按归属角色分条, 圈定后精确
     * 命中唯一键), 与查看者身份无关
     */
    PurseEnum.User accountType();
}
