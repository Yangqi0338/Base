package com.newzkl.platform.base.biz.account.model.level.res;

import com.newzkl.platform.base.biz.account.model.level.vo.ConditionVO;
import com.newzkl.platform.base.biz.account.model.level.vo.PermissionVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 等级模板出参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LevelRes extends BaseRes {

    /**
     * 端
     */
    private AccountEnum.Client type;

    /**
     * 权益场景
     */
    private PrivilegeEnum.PlanType planType;

    /**
     * 级别
     */
    private Integer value;

    /**
     * 是否开启: 是 / 否, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo enable;

    /**
     * 等级名称
     */
    private String name;

    /**
     * 等级权益
     */
    private PermissionVO permission;

    /**
     * 展示排序
     */
    private Integer sort;

    /**
     * 升级条件
     */
    private ConditionVO condition;

    /**
     * 条件判断类型
     */
    private Integer conditionJudgeType;
}
