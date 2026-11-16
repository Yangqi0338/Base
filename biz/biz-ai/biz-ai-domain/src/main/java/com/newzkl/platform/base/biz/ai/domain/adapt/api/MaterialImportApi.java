package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.video.AiVideoMaterialImportCommand;

import java.util.List;

/**
 * 素材库导入端口
 *
 * <p>素材库在 content 域, 本端口承担创作记录导入状态查询与视频产物转存</p>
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

    /**
     * 转存 AI 视频为商品短视频素材并关联商品
     *
     * @param command 账号、商品、任务号、原片地址与时长
     */
    void importSpuVideo(AiVideoMaterialImportCommand command);
}
