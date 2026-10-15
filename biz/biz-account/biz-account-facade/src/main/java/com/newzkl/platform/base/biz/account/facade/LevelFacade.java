package com.newzkl.platform.base.biz.account.facade;


import com.newzkl.platform.base.biz.account.facade.model.LevelPermissionRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.ConditionCommand;
import com.newzkl.platform.base.common.ddd.facade.LevelRpcVO;
import com.newzkl.platform.base.common.ddd.facade.PermissionRpcVO;

/**
 * @author muc_fang
 * @Description: 字典
 * @date 2023/12/1411:51
 */
public interface LevelFacade {
    /**
     * 等级计算 : null 表示不满足任何等级
     *
     * @param conditionCommand
     * @return
     */
    Integer executeLevel(ConditionCommand conditionCommand);

    /**
     * 权益配置值对象
     *
     * @param query 查询条件 (身份 + 等级)
     * @return 权益配置
     */
    PermissionRpcVO levelPermissionVO(LevelPermissionRpcQuery query);
}
