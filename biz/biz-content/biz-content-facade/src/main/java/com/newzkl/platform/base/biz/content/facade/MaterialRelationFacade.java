package com.newzkl.platform.base.biz.content.facade;

import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuIdsRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;

import java.util.List;

/**
 * 素材关联跨域服务
 *
 * <p>商品短视频绑定在素材上传时由内容域完成, 本 facade 只保留商品域读取能力</p>
 *
 * @author KC
 */
public interface MaterialRelationFacade {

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
