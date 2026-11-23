package com.newzkl.platform.base.biz.course.action.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.service.LearningCategoryDomain;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCategoryQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningCategoryReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCategoryRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学习分类管理
 *
 * @author noah
 */
@RestController
@RequestMapping("/learning/category")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.ADMIN})
public class LearningCategoryController {

    private final LearningCategoryDomain learningCategoryDomain;

    /**
     * 新增学习分类
     *
     * @param req 分类请求
     * @return 分类视图
     */
    @FuncPermission("新增学习分类")
    @PostMapping("/add")
    public PlatformResult<LearningCategoryRes> add(@Validated @RequestBody LearningCategoryReq req) {
        ThrowsException.isTrue(req.getId() != null, BaseErrorCode.PARAM, "请求参数不合法");
        return PlatformResult.success(learningCategoryDomain.addCategory(req));
    }

    /**
     * 编辑学习分类
     *
     * @param req 分类请求
     * @return 分类视图
     */
    @FuncPermission("编辑学习分类")
    @PostMapping("/edit")
    public PlatformResult<LearningCategoryRes> edit(@Validated @RequestBody LearningCategoryReq req) {
        ThrowsException.isNull(req.getId(), BaseErrorCode.PARAM, "分类主键不能为空");
        return PlatformResult.success(learningCategoryDomain.editCategory(req));
    }

    /**
     * 启用/禁用学习分类
     *
     * @param id 分类主键
     * @param enable 是否启用, true 启用 false 禁用
     * @return 是否成功
     */
    @FuncPermission("启用/禁用学习分类")
    @PostMapping("/changeEnable/{id}/{enable}")
    public PlatformResult<Boolean> changeEnable(@PathVariable("id") Long id, @PathVariable("enable") Boolean enable) {
        return PlatformResult.success(learningCategoryDomain.changeCategoryEnable(id, enable));
    }

    /**
     * 删除学习分类, 被上架内容引用时拒绝
     *
     * @param id 分类主键
     * @return 是否成功
     */
    @FuncPermission("删除学习分类")
    @PostMapping("/delete/{id}")
    public PlatformResult<Boolean> delete(@PathVariable("id") Long id) {
        return PlatformResult.success(learningCategoryDomain.deleteCategory(id));
    }

    /**
     * 按主键查学习分类
     *
     * @param id 分类主键
     * @return 分类视图
     */
    @GetMapping("/get/{id}")
    public PlatformResult<LearningCategoryRes> get(@PathVariable("id") Long id) {
        return PlatformResult.success(learningCategoryDomain.getCategoryById(id));
    }

    /**
     * 分页查学习分类
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<IPage<LearningCategoryRes>> page(@RequestBody LearningCategoryQuery query) {
        return PlatformResult.success(learningCategoryDomain.pageCategory(query));
    }

    /**
     * 查全部启用学习分类
     *
     * @return 分类列表
     */
    @GetMapping("/listEnabled")
    public PlatformResult<List<LearningCategoryRes>> listEnabled() {
        return PlatformResult.success(learningCategoryDomain.listCategoryEnabled());
    }

    /**
     * 供应商/渠道商端查学习中心启用分类, 分类 tab 用
     *
     * @return 分类列表, 按 sort 升序
     */
    @RoleLimit(value = {AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.CHANNEL})
    @GetMapping("/visible/list")
    public PlatformResult<List<LearningCategoryRes>> visibleList() {
        return PlatformResult.success(learningCategoryDomain.listCategoryVisible());
    }
}
