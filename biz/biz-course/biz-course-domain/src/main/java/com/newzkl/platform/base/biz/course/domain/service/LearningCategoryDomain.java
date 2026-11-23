package com.newzkl.platform.base.biz.course.domain.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCategoryQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningCategoryReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCategoryRes;

import java.util.List;

/**
 * 学习分类领域服务, 身份取当前登录人
 *
 * @author noah
 */
public interface LearningCategoryDomain {

    /**
     * 新增分类, 编号由业务码生成
     */
    LearningCategoryRes addCategory(LearningCategoryReq req);

    /**
     * 编辑分类, 名称需唯一
     */
    LearningCategoryRes editCategory(LearningCategoryReq req);

    /**
     * 启用/禁用分类
     *
     * @param id 分类主键
     * @param enable 是否启用, true 启用 false 禁用
     * @return 是否成功
     */
    boolean changeCategoryEnable(Long id, boolean enable);

    /**
     * 按主键查分类
     */
    LearningCategoryRes getCategoryById(Long id);

    /**
     * 分页查分类
     */
    IPage<LearningCategoryRes> pageCategory(LearningCategoryQuery query);

    /**
     * 查全部启用分类
     */
    List<LearningCategoryRes> listCategoryEnabled();

    /**
     * 查学习中心可见分类, 供应商/渠道商端分类 tab 用
     *
     * <p>口径固定 PLATFORM 身份的启用分类, 按 sort 升序</p>
     *
     * @return 分类列表, 永远非 null
     */
    List<LearningCategoryRes> listCategoryVisible();

    /**
     * 删除分类, 被上架内容引用时拒绝
     */
    boolean deleteCategory(Long id);
}
