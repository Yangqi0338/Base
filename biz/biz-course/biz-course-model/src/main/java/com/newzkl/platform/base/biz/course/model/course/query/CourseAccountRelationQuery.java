package com.newzkl.platform.base.biz.course.model.course.query;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;


import lombok.EqualsAndHashCode;
import java.util.List;


import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 课程-用户拥有关系查询条件
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CourseAccountRelationQuery extends QuerySupport {

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 用户身份
     */
    private AccountEnum.Identity identity;

    /**
     * 课程ID集合
     */
    private List<Long> courseIds;
}
