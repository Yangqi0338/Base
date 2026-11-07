package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseDO;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 课程 DAO
 *
 * @author KC
 */
@Mapper
public interface CourseDAO extends BaseMapper<CourseDO> {

    /**
     * 构建课程查询条件
     *
     * <p>条件按 Query 字段非空/非空串追加, 全部为空时不附加任何过滤。
     * 身份口径取 Query 自带 identity, 为 null 时按课程域口径兜底 CHANNEL(渠道商课程),
     * 学习侧调用前须置 PLATFORM。分类条件为 FIND_IN_SET 匹配分类ID串(category_id 为逗号分隔串)。</p>
     *
     * @param query 查询条件, identity 允许为 null(兜底 CHANNEL)
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<CourseDO> getLw(CourseQuery query) {
        AccountEnum.Identity identity = query.getIdentity();
        if (identity == null) {
            identity = AccountEnum.Identity.CHANNEL;
        }
        BaseLambdaQueryWrapper<CourseDO> wrapper = new BaseLambdaQueryWrapper<CourseDO>()
                .notEmptyIn(CourseDO::getId, query.getIdList())
                .notNullEq(CourseDO::getIdentity, identity)
                .notEmptyEq(CourseDO::getCourseNo, query.getCourseNo())
                .notEmptyLike(CourseDO::getTitle, query.getTitle())
                .findInSet(CourseDO::getCategoryId,
                        query.getCategoryId() == null ? null : String.valueOf(query.getCategoryId()))
                .notEmptyIn(CourseDO::getLecturerId, query.getLecturerIds())
                .notNullEq(CourseDO::getIsEnabled, query.getIsEnabled())
                .between(CourseDO::getCreateTime, query.getCreateTime());
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 取平台学习内容当前最大编号序号
     *
     * <p>含已删, 保证自增不复用; 平台编号形如 {@code NP12}, 取数字段最大值。</p>
     *
     * @return 最大序号, 无平台内容时返回 null
     */
    @Select("SELECT MAX(CAST(SUBSTRING(course_no, 3) AS UNSIGNED)) FROM course "
            + "WHERE identity = 1 AND course_no LIKE 'NP%'")
    Long maxPlatformCourseNoSeq();
}
