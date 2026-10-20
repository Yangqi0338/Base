package com.newzkl.platform.base.biz.content.facade;

import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuIdsRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoSyncRpcReq;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;

import java.util.List;

/**
 * 素材关联跨域服务
 *
 * <p>商品域经本服务维护/读取 SPU 短视频绑定; 绑定规则(素材归属/来源/一视频一 SPU)由内容域裁决,
 * 商品域只负责传入 SPU 与素材主键</p>
 *
 * @author KC
 */
public interface MaterialRelationFacade {

    /**
     * 同步 SPU 短视频绑定 (全量覆盖)
     *
     * @param req 同步入参; materialIds 为空列表表示清空
     */
    void syncSpuVideos(MaterialSpuVideoSyncRpcReq req);

    /**
     * 查询 SPU 绑定的短视频
     *
     * @param query 查询入参(SPU 主键)
     * @return 短视频列表, 未绑定返回空列表
     */
    List<MaterialVideoVO> listSpuVideos(MaterialSpuVideoRpcQuery query);

    /**
     * 批量判断哪些 SPU 已绑定短视频
     *
     * @param query 查询入参(SPU 主键列表)
     * @return 已绑定短视频的 SPU 主键列表
     */
    List<Long> spuIdsWithVideos(MaterialSpuIdsRpcQuery query);
}
