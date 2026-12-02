package com.newzkl.platform.base.biz.content.domain.adapt.api;

import java.util.Map;

/**
 * 素材文件夹出站端口
 *
 * <p>文件夹归 biz-sys 管理; 本域只解析落点并上报条目增减</p>
 *
 * @author KC
 */
public interface FolderApi {

    /**
     * 解析素材应落入的文件夹
     *
     * @param accountId 账号 ID
     * @param folderId  指定文件夹, 为空取默认文件夹
     * @return 文件夹主键
     * @throws com.newzkl.platform.base.common.core.model.exception.BusinessException 文件夹不存在或不属于该账号
     */
    Long resolve(Long accountId, Long folderId);

    /**
     * 上报文件夹条目增减
     *
     * <p>事务内调用时随事务提交后投递; 增量为 0 的文件夹忽略</p>
     *
     * @param accountId 账号 ID
     * @param deltas    文件夹主键 → 增量
     */
    void publishCount(Long accountId, Map<Long, Integer> deltas);
}
