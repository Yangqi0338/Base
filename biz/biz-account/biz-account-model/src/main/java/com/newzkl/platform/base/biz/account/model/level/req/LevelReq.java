package com.newzkl.platform.base.biz.account.model.level.req;

import com.newzkl.platform.base.biz.account.model.level.vo.ConditionVO;
import com.newzkl.platform.base.biz.account.model.level.vo.PermissionVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 等级模板写入入参
 *
 * <p>id 为空新增, 非空修改; 修改时端、权益场景与级别不可变更</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LevelReq extends BaseReq {

    /**
     * 端
     */
    @NotNull(message = "端类型不能为空")
    private AccountEnum.Client type;

    /**
     * 权益场景
     */
    @NotNull(message = "权益场景不能为空")
    private PrivilegeEnum.PlanType planType;

    /**
     * 级别
     */
    @NotNull(message = "级别不能为空")
    @Min(value = 1, message = "级别必须大于 0")
    private Integer value;

    /**
     * 是否开启: 是 / 否, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo enable;

    /**
     * 等级名称
     */
    @NotBlank(message = "等级名称不能为空")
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
