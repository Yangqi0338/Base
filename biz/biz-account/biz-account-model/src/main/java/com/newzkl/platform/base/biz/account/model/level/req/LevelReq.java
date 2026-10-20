package com.newzkl.platform.base.biz.account.model.level.req;

import com.newzkl.platform.base.biz.account.model.level.vo.ConditionVO;
import com.newzkl.platform.base.biz.account.model.level.vo.PermissionVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 等级写入入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LevelReq extends BaseReq {

    /**
     * 类型 (角色 ID)
     */
    private Integer type;

    /**
     * 是否开启: 是 / 否, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo enable;

    /**
     * 等级名称
     */
    private String name;

    /**
     * 等级权限
     */
    private PermissionVO permission;

    /**
     * 升级条件
     */
    private ConditionVO condition;
}
