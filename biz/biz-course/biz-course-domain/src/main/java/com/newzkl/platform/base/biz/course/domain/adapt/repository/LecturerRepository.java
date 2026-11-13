package com.newzkl.platform.base.biz.course.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.model.lecturer.query.LecturerQuery;
import com.newzkl.platform.base.biz.course.model.lecturer.req.LecturerReq;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.List;

/**
 * 讲师仓储端口
 *
 * @author KC
 */
public interface LecturerRepository {

    /**
     * 新增或更新讲师, 身份口径取 req.identity(默认 CHANNEL, 学习侧须先置 PLATFORM)
     *
     * @param req 讲师请求
     * @return 讲师主键
     */
    Long save(LecturerReq req);

    /**
     * 按主键查讲师(身份口径参数化)
     *
     * @param id       讲师主键
     * @param identity 身份口径, 课程侧传 CHANNEL, 学习发布人传 PLATFORM
     * @return 讲师视图, 不存在返回 null
     */
    LecturerRes detail(Long id, AccountEnum.Identity identity);

    /**
     * 分页查讲师, 身份口径取 query.identity, 为 null 时兜底 CHANNEL
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<LecturerRes> pageList(LecturerQuery query);

    /**
     * 查全部启用讲师(身份口径参数化)
     *
     * @param identity 身份口径, 课程侧传 CHANNEL, 学习发布人传 PLATFORM
     * @return 讲师列表, 永远非 null
     */
    List<LecturerRes> listAllEnabled(AccountEnum.Identity identity);

    /**
     * 按金牌标识查讲师主键集合
     * @param isTop 是否金牌
     * @return 讲师主键列表, 永远非 null
     */
    List<Long> idListByIsTop(CommonEnum.YesOrNo isTop);

    /**
     * 按主体账号ID查讲师
     *
     * @param mainAccountId 主体账号ID
     * @return 讲师视图, 不存在返回 null
     */
    LecturerRes getByMainAccountId(Long mainAccountId);

    /**
     * 更新启用状态
     *
     * @param id        讲师主键
     * @param isEnabled 启用状态 1-启用 0-禁用
     * @return 是否更新成功
     */
    boolean updateEnabled(Long id, CommonEnum.YesOrNo isEnabled);

    /**
     * 冗余字段回填讲师分类名称
     *
     * @param id                    讲师主键
     * @param lecturerCategoryName  讲师分类名称
     * @return 是否更新成功
     */
    boolean updateCategoryName(Long id, String lecturerCategoryName);

    /**
     * 判断同一主体账号下讲师是否已存在
     *
     * @param mainAccountId 主体账号ID
     * @param excludeId     排除的主键, 编辑场景传自身 id, 新增传 null
     * @return 是否存在
     */
    boolean existsByMainAccountId(Long mainAccountId, Long excludeId);

    /**
     * 统计引用指定分类的讲师数(不分身份口径, 删除分类前校验用)
     *
     * @param lecturerCategoryId 讲师分类主键
     * @return 引用该分类的讲师数
     */
    long countByCategoryId(Long lecturerCategoryId);

    /**
     * 关注数增减
     *
     * @param id    讲师主键
     * @param delta 增量, 取关传负数
     * @return 是否更新成功
     */
    boolean addFollowCount(Long id, int delta);

    /**
     * 逻辑删除讲师
     *
     * @param idList 讲师主键列表
     * @return 是否删除成功
     */
    boolean delete(List<Long> idList);
}
