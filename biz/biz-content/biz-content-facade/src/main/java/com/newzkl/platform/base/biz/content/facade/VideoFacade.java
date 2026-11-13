package com.newzkl.platform.base.biz.content.facade;

import com.newzkl.platform.base.biz.content.facade.model.GoodsVideoCreateRpcCommand;

/**
 * 视频跨域服务
 *
 * <p>提供商品视频创建能力</p>
 *
 * @author KC
 */
public interface VideoFacade {

    /**
     * 为门店商品创建营销视频
     *
     * @param command 商品视频创建命令
     * @return 创建的视频ID
     */
    Long createGoodsVideo(GoodsVideoCreateRpcCommand command);

    /**
     * 下架商品营销视频
     *
     * @param videoId 视频ID
     */
    void offlineGoodsVideo(Long videoId);
}
