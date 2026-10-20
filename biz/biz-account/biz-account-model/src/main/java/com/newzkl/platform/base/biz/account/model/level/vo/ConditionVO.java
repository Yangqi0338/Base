package com.newzkl.platform.base.biz.account.model.level.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 等级升级条件值对象
 *
 * @author KC
 */
@Data
public class ConditionVO implements Serializable {

    /**
     * 条件有效性类型: 0 满足任意一项 1 全部满足
     */
    private Integer conditionJudgeType;

    /**
     * 入会礼包条件
     */
    private PackCondition pack;
}
