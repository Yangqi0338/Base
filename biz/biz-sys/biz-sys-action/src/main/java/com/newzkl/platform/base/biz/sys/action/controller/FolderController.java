package com.newzkl.platform.base.biz.sys.action.controller;

import com.newzkl.platform.base.biz.sys.domain.service.FolderDomain;
import com.newzkl.platform.base.biz.sys.model.folder.req.FolderSaveReq;
import com.newzkl.platform.base.biz.sys.model.folder.req.FolderTypeReq;
import com.newzkl.platform.base.biz.sys.model.folder.res.FolderRes;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文件夹控制器
 *
 * <p>所有操作按当前登录账号隔离</p>
 *
 * @author KC
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/folder")
public class FolderController {

    private final FolderDomain folderDomain;

    /**
     * 查询文件夹列表
     *
     * <p>默认文件夹不存在时自动创建, 结果中默认文件夹排首位</p>
     *
     * @param req 文件夹业务类型
     * @return 文件夹列表
     */
    @PostMapping("/list")
    public PlatformResult<List<FolderRes>> list(@Valid @RequestBody FolderTypeReq req) {
        return PlatformResult.success(folderDomain.list(SecurityUtils.getAccountId(), req.getType()));
    }

    /**
     * 新增或编辑文件夹
     *
     * @param req 保存请求, id 为空新增
     * @return 文件夹主键
     */
    @PostMapping("/save")
    public PlatformResult<Long> save(@Valid @RequestBody FolderSaveReq req) {
        return PlatformResult.success(folderDomain.save(SecurityUtils.getAccountId(), req));
    }

    /**
     * 删除文件夹
     *
     * <p>默认文件夹与非空文件夹不可删除</p>
     *
     * @param command 文件夹主键
     * @return 是否删除成功
     */
    @PostMapping("/delete")
    public PlatformResult<Boolean> delete(@Valid @RequestBody IdCommand command) {
        folderDomain.delete(SecurityUtils.getAccountId(), command.getId());
        return PlatformResult.success(Boolean.TRUE);
    }
}
