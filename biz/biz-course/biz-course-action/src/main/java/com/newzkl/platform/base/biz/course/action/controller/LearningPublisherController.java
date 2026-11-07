package com.newzkl.platform.base.biz.course.action.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.service.LearningPublisherDomain;
import com.newzkl.platform.base.biz.course.model.lecturer.query.LecturerQuery;
import com.newzkl.platform.base.biz.course.model.lecturer.req.LecturerReq;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学习发布人管理, 发布人即讲师, 数据按当前登录人身份; 写接口仅平台端, 其余端只读
 *
 * @author noah
 */
@RestController
@RequestMapping("/learning/publisher")
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL,
        AccountEnum.Client.SUPPLIER, AccountEnum.Client.USER})
public class LearningPublisherController {

    private final LearningPublisherDomain learningPublisherDomain;

    /**
     * 新增发布人
     *
     * @param req 发布人请求
     * @return 发布人视图
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("新增学习发布人")
    @PostMapping("/add")
    public PlatformResult<LecturerRes> add(@RequestBody LecturerReq req) {
        ThrowsException.isTrue(req.getId() != null, BaseErrorCode.PARAM, "请求参数不合法");
        return PlatformResult.success(learningPublisherDomain.addPublisher(req));
    }

    /**
     * 编辑发布人
     *
     * @param req 发布人请求
     * @return 发布人视图
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("编辑学习发布人")
    @PostMapping("/edit")
    public PlatformResult<LecturerRes> edit(@RequestBody LecturerReq req) {
        ThrowsException.isNull(req.getId(), BaseErrorCode.PARAM, "发布人主键不能为空");
        return PlatformResult.success(learningPublisherDomain.editPublisher(req));
    }

    /**
     * 启用/禁用发布人
     *
     * @param id 发布人主键
     * @param enable 是否启用, true 启用 false 禁用
     * @return 是否成功
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("启用/禁用学习发布人")
    @PostMapping("/changeEnable/{id}/{enable}")
    public PlatformResult<Boolean> changeEnable(@PathVariable("id") Long id, @PathVariable("enable") Boolean enable) {
        return PlatformResult.success(learningPublisherDomain.changePublisherEnable(id, enable));
    }

    /**
     * 删除发布人
     *
     * @param id 发布人主键
     * @return 是否成功
     */
    @RoleLimit(client = AccountEnum.Client.ADMIN)
    @FuncPermission("删除学习发布人")
    @PostMapping("/delete/{id}")
    public PlatformResult<Boolean> delete(@PathVariable("id") Long id) {
        return PlatformResult.success(learningPublisherDomain.deletePublisher(id));
    }

    /**
     * 按主键查发布人
     *
     * @param id 发布人主键
     * @return 发布人视图
     */
    @GetMapping("/get/{id}")
    public PlatformResult<LecturerRes> get(@PathVariable("id") Long id) {
        return PlatformResult.success(learningPublisherDomain.getPublisherById(id));
    }

    /**
     * 分页查发布人
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<IPage<LecturerRes>> page(@RequestBody LecturerQuery query) {
        return PlatformResult.success(learningPublisherDomain.pagePublisher(query));
    }

    /**
     * 查全部启用发布人
     *
     * @return 发布人列表
     */
    @GetMapping("/listEnabled")
    public PlatformResult<List<LecturerRes>> listEnabled() {
        return PlatformResult.success(learningPublisherDomain.listPublisherEnabled());
    }
}
