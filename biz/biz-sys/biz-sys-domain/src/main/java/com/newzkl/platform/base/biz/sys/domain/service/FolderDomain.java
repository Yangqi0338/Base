package com.newzkl.platform.base.biz.sys.domain.service;

import com.newzkl.platform.base.biz.sys.model.folder.event.FolderCountEvent;
import com.newzkl.platform.base.biz.sys.model.folder.req.FolderSaveReq;
import com.newzkl.platform.base.biz.sys.model.folder.res.FolderRes;
import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;

import java.util.List;

/**
 * 文件夹领域服务
 *
 * <p>文件夹按账号、业务类型隔离; 条目数量由业务域 MQ 增量维护</p>
 *
 * @author KC
 */
public interface FolderDomain {

    /**
     * 查询账号某类型的全部文件夹
     *
     * <p>默认文件夹不存在时先懒建, 结果中默认文件夹排首位</p>
     *
     * @param accountId 账号 ID
     * @param type      文件夹业务类型
     * @return 文件夹列表, 恒非 null
     */
    List<FolderRes> list(Long accountId, FolderEnum.Type type);

    /**
     * 新增或编辑文件夹
     *
     * @param accountId 账号 ID
     * @param req       保存请求
     * @return 文件夹主键
     */
    Long save(Long accountId, FolderSaveReq req);

    /**
     * 删除文件夹
     *
     * <p>默认文件夹与非空文件夹不可删除</p>
     *
     * @param accountId 账号 ID
     * @param id        文件夹主键
     */
    void delete(Long accountId, Long id);

    /**
     * 取默认文件夹主键, 不存在则懒建
     *
     * @param accountId 账号 ID
     * @param type      文件夹业务类型
     * @return 默认文件夹主键
     */
    Long defaultFolderId(Long accountId, FolderEnum.Type type);

    /**
     * 校验文件夹归属并返回
     *
     * @param accountId 账号 ID
     * @param type      文件夹业务类型
     * @param id        文件夹主键
     * @return 文件夹
     * @throws com.newzkl.platform.base.common.core.model.exception.BusinessException 文件夹不存在或不属于该账号
     */
    FolderRes require(Long accountId, FolderEnum.Type type, Long id);

    /**
     * 应用条目数量增量
     *
     * @param event 增量事件
     */
    void applyCount(FolderCountEvent event);
}
