package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.List;

/**
 * 素材库导入状态查询端口
 *
 * <p>素材库在 content 域, 本端口承担创作记录导入状态查询</p>
 *
 * @author Reach
 */
public interface MaterialImportApi {

    /**
     * 批量判定创作任务产出是否已转入素材库
     *
     * @param accountId 账号 ID
     * @param taskNos   创作任务号列表
     * @return 已转入素材库的任务号集合, 去重
     */
    List<String> importedTaskNos(Long accountId, List<String> taskNos);
}
