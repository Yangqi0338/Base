package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.account.model.level.vo.ConditionVO;
import com.newzkl.platform.base.biz.account.model.level.vo.PermissionVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.RawJsonStringTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 等级持久化对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class LevelDO extends BaseDO {

    /**
     * 类型
     * @ext 角色 ID
     */
    @Index
    private Long type;

    /**
     * 是否开启: 是 / 否, 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo enable;

    /**
     * 等级值
     * @ext 1 2 3 ...
     */
    private Integer value;

    /**
     * 等级名称
     */
    private String name;

    /**
     * 等级权限
     * @ext JSON 列
     */
    @JsonSerializable
    private PermissionVO permission;

    /**
     * 升级条件
     * @ext JSON 列
     */
    @JsonSerializable
    @TableField(value = "`condition`")
    private ConditionVO condition;

    /**
     * 条件判断类型
     * @ext 0 满足任意一项, 1 全部满足
     */
    private Integer conditionJudgeType;
}
