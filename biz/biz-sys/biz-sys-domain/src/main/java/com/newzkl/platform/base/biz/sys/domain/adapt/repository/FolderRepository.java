package com.newzkl.platform.base.biz.sys.domain.adapt.repository;

import com.newzkl.platform.base.biz.sys.model.folder.query.FolderQuery;
import com.newzkl.platform.base.biz.sys.model.folder.res.FolderRes;

import java.util.List;

/**
 * 文件夹仓储端口
 *
 * @author KC
 */
public interface FolderRepository {

    /**
     * 新增文件夹
     *
     * @param folder 文件夹
     * @return 文件夹主键
     */
    Long insert(FolderRes folder);

    /**
     * 按主键更新文件夹非空字段
     *
     * @param folder 文件夹
     * @return 影响行数
     */
    int updateById(FolderRes folder);

    /**
     * 查询文件夹列表
     *
     * @param query 查询条件
     * @return 文件夹列表, 恒非 null
     */
    List<FolderRes> list(FolderQuery query);

    /**
     * 查询单个文件夹
     *
     * @param query 查询条件
     * @return 文件夹, 未命中返回 null
     */
    FolderRes detail(FolderQuery query);

    /**
     * 统计文件夹数量
     *
     * @param query 查询条件
     * @return 数量
     */
    int count(FolderQuery query);

    /**
     * 按条件逻辑删除文件夹
     *
     * @param query 删除条件
     * @return 影响行数
     */
    int delete(FolderQuery query);

    /**
     * 原子增减条目数量
     *
     * <p>结果不低于 0</p>
     *
     * @param accountId 账号 ID
     * @param folderId  文件夹主键
     * @param delta     增量, 负数为减少
     * @return 影响行数
     */
    int incrCount(Long accountId, Long folderId, int delta);
}
