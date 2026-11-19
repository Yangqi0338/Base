package com.newzkl.platform.base.biz.content.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.service.ProjectDomain;
import com.newzkl.platform.base.biz.content.model.query.ProjectQuery;
import com.newzkl.platform.base.biz.content.model.req.ProjectSaveReq;
import com.newzkl.platform.base.biz.content.model.res.ProjectRes;
import com.newzkl.platform.base.common.core.model.check.UpdateCommand;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import jakarta.validation.groups.Default;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


/**
 * 平台-项目控制器
 *
 * @author KC
 */
@RestController("contentProjectController")
@RequestMapping("/project")
@RequiredArgsConstructor
@FuncPermission("平台-项目")
public class ProjectController {

    private final ProjectDomain projectDomain;

    /**
     * 项目详情
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("/{id}")
    @ApiPending
    public PlatformResult<ProjectRes> detail(@PathVariable Long id) {
        return PlatformResult.success(projectDomain.detail(id));
    }

    /**
     * 感兴趣
     *
     * @param id       主键
     * @param interest 0 不感兴趣 1 感兴趣
     * @return 空结果
     */
    @PostMapping("/{id}/{interest}")
    @FuncPermission("感兴趣")
    @ApiPending
    public PlatformResult<Void> interest(@PathVariable Long id, @PathVariable Integer interest) {
        projectDomain.interest(id, CommonEnum.YesOrNo.getByCode(interest));
        return PlatformResult.success();
    }

    /**
     * 新增项目
     *
     * @param saveReq 保存请求
     * @return 新增项目主键
     */
    @PostMapping("/add")
    @FuncPermission("新增项目")
    public PlatformResult<Long> add(@Validated @RequestBody ProjectSaveReq saveReq) {
        return PlatformResult.success(projectDomain.add(saveReq));
    }

    /**
     * 编辑项目
     *
     * @param saveReq 保存请求, id 必填
     * @return 空结果
     */
    @PutMapping("/edit")
    @FuncPermission("编辑项目")
    public PlatformResult<Void> edit(@Validated({UpdateCommand.class, Default.class})
                                     @RequestBody ProjectSaveReq saveReq) {
        projectDomain.edit(saveReq);
        return PlatformResult.success();
    }

    /**
     * 删除项目
     *
     * @param id 主键
     * @return 空结果
     */
    @DeleteMapping("/del/{id}")
    @FuncPermission("删除项目")
    @ApiPending
    public PlatformResult<Void> del(@PathVariable Long id) {
        projectDomain.del(id);
        return PlatformResult.success();
    }

    /**
     * 查询项目分页
     *
     * @param query 查询条件
     * @return 项目分页
     */
    @PostMapping("/queryPage")
    public PlatformResult<Page<ProjectRes>> queryPage(@RequestBody ProjectQuery query) {
        query.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(projectDomain.queryPage(query));
    }

}
