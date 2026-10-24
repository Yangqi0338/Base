package com.newzkl.platform.base.biz.course.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseCreatorDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 课程-用户拥有关系 (中间表)
 *
 * <p>记录用户已购买/拥有的课程。courseId + accountId + identity 联合唯一。
 * 物理主键为雪花ID, 业务查询按联合索引。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "course_account_identity", fields = {"courseId", "accountId", "identity"}, type = IndexTypeEnum.UNIQUE),
        @TableIndex(name = "account_course", fields = {"accountId", "courseId"}),
        @TableIndex(name = "course", fields = {"courseId"})
})
public class CourseAccountRelationDO extends BaseCreatorDO {

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 用户账号ID
     */
    private Long accountId;

    /**
     * 用户身份
     */
    private AccountEnum.Identity identity;

    /**
     * 课程编号
     */
    private String courseNo;
}
