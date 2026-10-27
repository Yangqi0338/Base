package com.newzkl.platform.base.biz.course.action.controller;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.service.CourseDomain;
import com.newzkl.platform.base.biz.course.model.category.query.CourseCategoryQuery;
import com.newzkl.platform.base.biz.course.model.category.req.CourseCategoryReq;
import com.newzkl.platform.base.biz.course.model.category.res.CourseCategoryRes;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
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
 * 课程分类管理
 *
 * @author KC
 */
@RestController
@RequestMapping("/courseCategory")
@RequiredArgsConstructor
@FuncPermission("课程分类管理")
public class CourseCategoryController {

    private final CourseDomain courseDomain;

    /**
     * 新增课程分类
     *
     * @param req 分类请求
     * @return 分类视图
     */
    @PostMapping("/add")
    @FuncPermission("新增课程分类")
    public PlatformResult<CourseCategoryRes> add(@Validated @RequestBody CourseCategoryReq req) {
        ThrowsException.isTrue(req.getId() != null, BaseErrorCode.PARAM, "请求参数不合法");
        return PlatformResult.success(courseDomain.addCategory(req));
    }

    /**
     * 编辑课程分类
     *
     * @param req 分类请求
     * @return 分类视图
     */
    @PostMapping("/edit")
    @FuncPermission("编辑课程分类")
    public PlatformResult<CourseCategoryRes> edit(@Validated @RequestBody CourseCategoryReq req) {
        CommonUtil.validate(req, CourseCategoryReq::getId);
        return PlatformResult.success(courseDomain.editCategory(req));
    }

    /**
     * 启用课程分类
     *
     * @param id 分类主键
     * @return 是否成功
     */
    @PostMapping("/enable/{id}")
    @FuncPermission("启用课程分类")
    @ApiPending
    public PlatformResult<Boolean> enable(@PathVariable("id") Long id) {
        return PlatformResult.success(courseDomain.enableCategory(id));
    }

    /**
     * 禁用课程分类
     *
     * @param id 分类主键
     * @return 是否成功
     */
    @PostMapping("/disable/{id}")
    @FuncPermission("禁用课程分类")
    @ApiPending
    public PlatformResult<Boolean> disable(@PathVariable("id") Long id) {
        return PlatformResult.success(courseDomain.disableCategory(id));
    }

    /**
     * 按主键查课程分类
     *
     * @param id 分类主键
     * @return 分类视图
     */
    @GetMapping("/get/{id}")
    @ApiPending
    public PlatformResult<CourseCategoryRes> get(@PathVariable("id") Long id) {
        return PlatformResult.success(courseDomain.getCategoryById(id));
    }

    /**
     * 分页查课程分类
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<IPage<CourseCategoryRes>> page(@RequestBody CourseCategoryQuery query) {
        return PlatformResult.success(courseDomain.pageCategoryQuery(query));
    }

    /**
     * 查全部启用分类
     *
     * @return 平铺分类列表
     */
    @GetMapping("/listEnabled")
    public PlatformResult<List<CourseCategoryRes>> listEnabled() {
        return PlatformResult.success(courseDomain.listAllCategoryEnabled());
    }

    /**
     * 删除课程分类
     *
     * @param id 分类主键
     * @return 是否成功
     */
    @PostMapping("/delete/{id}")
    @FuncPermission("删除课程分类")
    @ApiPending
    public PlatformResult<Boolean> delete(@PathVariable("id") Long id) {
        return PlatformResult.success(courseDomain.deleteCategory(id));
    }

    /**
     * 批量删除课程分类
     *
     * @param idListCommand 主键列表命令
     * @return 是否成功
     */
    @PostMapping("/batchDelete")
    @FuncPermission("批量删除课程分类")
    public PlatformResult<Boolean> batchDelete(@Validated @RequestBody IdCommand idListCommand) {
        return PlatformResult.success(courseDomain.batchDeleteCategory(idListCommand.getIdList()));
    }

    /**
     * 恢复已删除分类
     *
     * @param id 分类主键
     * @return 是否成功
     */
    @PostMapping("/recover/{id}")
    @FuncPermission("恢复已删除分类")
    @ApiPending
    public PlatformResult<Boolean> recover(@PathVariable("id") Long id) {
        return PlatformResult.success(courseDomain.recoverCategory(id));
    }
}
