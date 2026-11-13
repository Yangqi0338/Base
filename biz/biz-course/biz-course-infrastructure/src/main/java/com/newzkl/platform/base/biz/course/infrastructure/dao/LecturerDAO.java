package com.newzkl.platform.base.biz.course.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.course.infrastructure.entity.LecturerDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.biz.course.model.lecturer.query.LecturerQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 讲师 DAO
 *
 * @author KC
 */
@Mapper
public interface LecturerDAO extends BaseMapper<LecturerDO> {

    /**
     * 构建讲师查询条件
     *
     * <p>条件按 Query 字段非空/非空串追加, 全部为空时不附加任何过滤: 分页列表、
     * 全部启用讲师 (isEnabled)、按主体账号取讲师 (mainAccountId)、主体账号唯一性校验
     * @param query 查询条件, identity 允许为 null(兜底 CHANNEL)
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<LecturerDO> getLw(LecturerQuery query) {
        AccountEnum.Identity identity = query.getIdentity();
        if (identity == null) {
            identity = AccountEnum.Identity.CHANNEL;
        }
        BaseLambdaQueryWrapper<LecturerDO> wrapper = new BaseLambdaQueryWrapper<LecturerDO>()
                .notEmptyIn(LecturerDO::getId, query.getIdList())
                .notNullEq(LecturerDO::getIdentity, identity)
                .notEmptyLike(LecturerDO::getLecturerName, query.getLecturerName())
                .notEmptyLike(LecturerDO::getMainAccount, query.getMainAccount())
                .notEmptyIn(LecturerDO::getMainAccountId, query.getMainAccountIds())
                .notNullEq(LecturerDO::getMainAccountId, query.getMainAccountId())
                .notNullEq(LecturerDO::getLecturerCategoryId, query.getLecturerCategoryId())
                .notNullEq(LecturerDO::getIsEnabled, query.getIsEnabled())
                .notNullEq(LecturerDO::getIsTop, query.getIsTop())
                .notNullNe(LecturerDO::getId, query.getNotId())
                .between(LecturerDO::getCreateTime, query.getCreateTime());
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 统计引用指定分类的讲师数(不分身份口径, 删除分类前校验用)
     *
     * @param lecturerCategoryId 讲师分类主键
     * @return 引用该分类的讲师数
     */
    default long countByCategoryId(Long lecturerCategoryId) {
        return selectCount(new BaseLambdaQueryWrapper<LecturerDO>()
                .notNullEq(LecturerDO::getLecturerCategoryId, lecturerCategoryId));
    }

    /**
     * 关注数增减
     *
     * <p>以 SQL 原子增减避免读改写竞态, 结果不小于 0。</p>
     *
     * @param id    讲师主键
     * @param delta 增量, 取关传负数
     * @return 受影响行数
     */
    @Update("UPDATE lecturer SET follow_count = GREATEST(IFNULL(follow_count, 0) + #{delta}, 0), "
            + "update_time = NOW() WHERE id = #{id} AND del_flag = 0")
    int addFollowCount(@Param("id") Long id, @Param("delta") int delta);
}
