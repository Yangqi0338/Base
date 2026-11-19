package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.biz.content.facade.VideoFacade;
import com.newzkl.platform.base.biz.content.facade.model.GoodsVideoCreateRpcCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 视频跨域服务实现
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class VideoFacadeImpl implements VideoFacade {

    private final VideoDomain videoDomain;

    @Override
    public Long createGoodsVideo(GoodsVideoCreateRpcCommand command) {
        return videoDomain.createGoodsVideo(
                command.getAccountId(),
                command.getMaterialId(),
                command.getGoodsId(),
                command.getSpuId(),
                command.getSupplierId(),
                command.getVideoCategoryId()
        );
    }

    @Override
    public void offlineGoodsVideo(Long videoId) {
        videoDomain.offlineGoodsVideo(videoId);
    }
}
