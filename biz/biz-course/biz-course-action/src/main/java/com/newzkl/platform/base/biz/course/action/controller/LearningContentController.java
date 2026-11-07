package com.newzkl.platform.base.biz.course.action.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.service.LearningContentDomain;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.biz.course.model.course.req.CourseReq;
import com.newzkl.platform.base.biz.course.model.course.res.CourseRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学习内容管理, 含供应商端查看, 数据按当前登录人身份; 写接口仅平台端, 其余端只读
 *
 * @author noah
 */
@RestController
@RequestMapping("/learning/content")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL,
        AccountEnum.Client.SUPPLIER, AccountEnum.Client.USER})
public class LearningContentController {

    private final LearningContentDomain learningContentDomain;

    /**
     * 新增学习内容
     *
     * @param req 内容请求
     * @return 内容视图
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("新增学习内容")
    @PostMapping("/add")
    public PlatformResult<CourseRes> add(@RequestBody CourseReq req) {
        ThrowsException.isTrue(req.getId() != null, BaseErrorCode.PARAM, "请求参数不合法");
        return PlatformResult.success(learningContentDomain.addContent(req));
    }

    /**
     * 编辑学习内容
     *
     * @param req 内容请求
     * @return 内容视图
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("编辑学习内容")
    @PostMapping("/edit")
    public PlatformResult<CourseRes> edit(@RequestBody CourseReq req) {
        ThrowsException.isNull(req.getId(), BaseErrorCode.PARAM, "内容主键不能为空");
        return PlatformResult.success(learningContentDomain.editContent(req));
    }

    /**
     * 按主键查学习内容
     *
     * @param id 内容主键
     * @return 内容视图
     */
    @GetMapping("/get/{id}")
    public PlatformResult<CourseRes> get(@PathVariable("id") Long id) {
        return PlatformResult.success(learningContentDomain.getContentById(id));
    }

    /**
     * 分页查学习内容
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<IPage<CourseRes>> page(@RequestBody CourseQuery query) {
        return PlatformResult.success(learningContentDomain.pageContent(query));
    }

    /**
     * 删除学习内容, 上架中的内容不可删除
     *
     * @param id 内容主键
     * @return 是否成功
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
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
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("批量上下架学习内容")
    @PostMapping("/batchShelf")
    public PlatformResult<Void> batchShelf(@RequestBody IdCommand idListCommand,
                                           @RequestParam CommonEnum.YesOrNo isEnabled) {
        learningContentDomain.batchShelfContent(idListCommand.getIdList(), isEnabled);
        return PlatformResult.success();
    }

    /**
     * 供应商端分页查已上架学习内容
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @PostMapping("/supplier/page")
    @RoleLimit(AccountEnum.Identity.SUPPLIER)
    public PlatformResult<IPage<CourseRes>> supplierPage(@RequestBody CourseQuery query) {
        return PlatformResult.success(learningContentDomain.supplierContentPage(query));
    }

    /**
     * 供应商端按主键查已上架学习内容
     *
     * @param id 内容主键
     * @return 内容视图
     */
    @GetMapping("/supplier/get/{id}")
    @RoleLimit(AccountEnum.Identity.SUPPLIER)
    public PlatformResult<CourseRes> supplierGet(@PathVariable("id") Long id) {
        return PlatformResult.success(learningContentDomain.supplierContentDetail(id));
    }
}
