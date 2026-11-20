package com.newzkl.platform.base.biz.account.action.controller;

import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.req.LevelReq;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 账号-权益等级模板
 *
 * @author KC
 */
@RestController
@RequestMapping("/account/privilegeLevel")
@RequiredArgsConstructor
@RoleLimit(client = AccountEnum.Client.ADMIN)
@FuncPermission("权益等级")
public class LevelController {

    private final LevelDomain levelDomain;

    /**
     * 等级模板保存
     *
     * <p>id 为空新增, 非空修改; 修改时端、权益场景与级别不可变更</p>
     *
     * @param levelReq 等级入参
     * @return 空结果
     */
    @PostMapping("/save")
    @FuncPermission("权益等级保存")
    @ApiPending
    public PlatformResult<Void> save(@Validated @RequestBody LevelReq levelReq) {
        levelDomain.save(levelReq);
        return PlatformResult.success();
    }

    /**
     * 等级模板列表
     *
     * @param levelQuery 等级查询
     * @return 等级列表
     */
    @PostMapping("/list")
    @ApiPending
    public PlatformResult<List<LevelRes>> list(@RequestBody LevelQuery levelQuery) {
        return PlatformResult.success(levelDomain.list(levelQuery));
    }
}
