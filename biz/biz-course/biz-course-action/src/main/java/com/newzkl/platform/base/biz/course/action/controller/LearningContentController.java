package com.newzkl.platform.base.biz.course.action.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.service.LearningContentDomain;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCategoryContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCollectQuery;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningContentReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCategoryContentRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningRecentRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学习内容管理
 *
 * @author noah
 */
@RestController
@RequestMapping("/learning/content")
@RequiredArgsConstructor
public class LearningContentController {

    private final LearningContentDomain learningContentDomain;

    /**
     * 新增学习内容
     *
     * @param req 内容请求
     * @return 内容视图
     */
    @FuncPermission("新增学习内容")
    @PostMapping("/add")
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    public PlatformResult<LearningContentRes> add(@Validated @RequestBody LearningContentReq req) {
        ThrowsException.isTrue(req.getId() != null, BaseErrorCode.PARAM, "请求参数不合法");
        return PlatformResult.success(learningContentDomain.addContent(req));
    }

    /**
     * 编辑学习内容
     *
     * @param req 内容请求
     * @return 内容视图
     */
    @FuncPermission("编辑学习内容")
    @PostMapping("/edit")
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    public PlatformResult<LearningContentRes> edit(@Validated @RequestBody LearningContentReq req) {
        ThrowsException.isNull(req.getId(), BaseErrorCode.PARAM, "内容主键不能为空");
        return PlatformResult.success(learningContentDomain.editContent(req));
    }

    /**
     * 按主键查学习内容
     *
     * @param id 内容主键
     * @return 内容视图
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @GetMapping("/get/{id}")
    public PlatformResult<LearningContentRes> get(@PathVariable("id") Long id) {
        return PlatformResult.success(learningContentDomain.getContentById(id));
    }

    /**
     * 分页查学习内容
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @PostMapping("/page")
    public PlatformResult<IPage<LearningContentRes>> page(@RequestBody LearningContentQuery query) {
        return PlatformResult.success(learningContentDomain.pageContent(query));
    }

    /**
     * 删除学习内容, 上架中的内容不可删除
     *
     * @param id 内容主键
     * @return 是否成功
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @FuncPermission("删除学习内容")
    @PostMapping("/delete/{id}")
    public PlatformResult<Boolean> delete(@PathVariable("id") Long id) {
        return PlatformResult.success(learningContentDomain.deleteContent(id));
    }

    /**
     * 批量上下架学习内容, 上架时未完善的内容跳过
     *
     * @param idListCommand 主键列表命令
     * @param isEnabled     目标状态 1-上架 0-下架
     * @return 无返回数据
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN})
    @FuncPermission("批量上下架学习内容")
    @PostMapping("/batchShelf")
    public PlatformResult<Void> batchShelf(@Validated @RequestBody IdCommand idListCommand,
                                           @RequestParam CommonEnum.YesOrNo isEnabled) {
        learningContentDomain.batchShelfContent(idListCommand.getIdList(), isEnabled);
        return PlatformResult.success();
    }

    /**
     * 分页查已上架学习内容
     */
    @RoleLimit(value = {AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.CHANNEL})
    @PostMapping("/visible/page")
    public PlatformResult<IPage<LearningContentRes>> visiblePage(@RequestBody LearningContentQuery query) {
        return PlatformResult.success(learningContentDomain.visibleContentPage(query));
    }

    /**
     * 按主键查已上架学习内容
     */
    @RoleLimit(value = {AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.CHANNEL})
    @GetMapping("/visible/get/{id}")
    public PlatformResult<LearningContentRes> visibleGet(@PathVariable("id") Long id) {
        return PlatformResult.success(learningContentDomain.visibleContentDetail(id));
    }

    /**
     * 供应商/渠道商端按分类批量查可见学习内容, 首页分区卡片用
     */
    @RoleLimit(value = {AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.CHANNEL})
    @PostMapping("/visible/category/list")
    public PlatformResult<List<LearningCategoryContentRes>> visibleCategoryList(@RequestBody List<LearningCategoryContentQuery> queries) {
        return PlatformResult.success(learningContentDomain.listCategoryVisibleContent(queries));
    }

    /**
     * 收藏或取消收藏内容
     *
     */
    @PostMapping("/collect/{courseId}")
    public PlatformResult<Void> collect(@PathVariable("courseId") Long courseId,
                                        @RequestParam CommonEnum.YesOrNo isCollect) {
        learningContentDomain.collect(courseId, isCollect);
        return PlatformResult.success();
    }

    /**
     * 当前登录人的收藏内容
     */
    @PostMapping("/collect/page")
    public PlatformResult<IPage<LearningContentRes>> collectPage(@RequestBody LearningCollectQuery query) {
        return PlatformResult.success(learningContentDomain.pageCollect(query));
    }

    /**
     * 当前登录人最近学习的内容
     */
    @GetMapping("/recent")
    public PlatformResult<List<LearningRecentRes>> recent(@RequestParam(value = "limit", required = false) Integer limit) {
        return PlatformResult.success(learningContentDomain.recentLearning(limit));
    }
}
