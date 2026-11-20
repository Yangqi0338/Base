package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.account.model.level.vo.ConditionVO;
import com.newzkl.platform.base.biz.account.model.level.vo.PermissionVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 等级模板持久化对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        // 等级模板以端 + 权益场景 + 级别唯一, 逻辑删除后置 NULL 以便重建同组合
        @TableIndex(name = "uk_client_plan_value", type = IndexTypeEnum.UNIQUE,
                fields = {"type", "planType", "value", "delFlag"})
})
public class LevelDO extends BaseDO {

    /**
     * 端
     */
    private AccountEnum.Client type;

    /**
     * 权益场景
     */
    private PrivilegeEnum.PlanType planType;

    /**
     * 是否开启: 是 / 否, 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo enable;

    /**
     * 级别
     * @ext 1 2 3 ...
     */
    private Integer value;

    /**
     * 等级名称
     */
    private String name;

    /**
     * 展示排序
     */
    private Integer sort;

    /**
     * 等级权益
     */
    @JsonSerializable
    private PermissionVO permission;

    /**
     * 升级条件
     * @ext 本期不读取, 保留为空
     */
    @JsonSerializable
    @TableField(value = "`condition`")
    private ConditionVO condition;

    /**
     * 条件判断类型
     * @ext 0 满足任意一项, 1 全部满足; 本期不读取
     */
    private Integer conditionJudgeType;
}
