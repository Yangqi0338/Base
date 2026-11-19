package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.VideoDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.VideoDO;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.res.VideoRes;
import com.newzkl.platform.base.biz.content.model.util.RecommendGroupsCheckUtil;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.RecommendGroupEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * 视频仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class VideoRepositoryImpl extends RepositorySupport implements VideoRepository {

    private final VideoDAO videoDAO;

    @Override
    public VideoDTO save(VideoReq req) {
        VideoDO videoDO = TransferUtils.transfer(req, VideoDO::new);
        videoDO.setIsVisible(CommonEnum.YesOrNo.YES);
        videoDO.setState(VideoEnum.State.NORMAL);
        videoDAO.insert(videoDO);
        return TransferUtils.transfer(videoDO, VideoDTO.class);
    }

    @Override
    public void deleteById(Long id) {
        videoDAO.deleteById(id);
    }

    @Override
    public int updateState(VideoQuery query, VideoEnum.State state) {
        return videoDAO.update(new VideoDO(), videoDAO.getLw(query).toUpdate().set(VideoDO::getState, state));
    }

    @Override
    public int count(VideoQuery query) {
        Long count = videoDAO.selectCount(videoDAO.getLw(query));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public void update(VideoReq req) {
        videoDAO.updateById(TransferUtils.transfer(req, VideoDO::new));
    }

    @Override
    public Page<VideoRes> getVideoPage(VideoQuery query) {
        query.setNotAccountId(Boolean.FALSE.equals(query.getOneself()) ? SecurityUtils.getAccountId() : null);
        Page<VideoDO> page = videoDAO.selectPage(RepositorySupport.page(query), videoDAO.getLw(query));
        return TransferUtils.transferPage(page, VideoRes.class);
    }

    @Override
    public List<VideoDTO> getVideoList(VideoQuery query) {
        return TransferUtils.transfers(listByQuery(query), VideoDTO::new);
    }

    private List<VideoDO> listByQuery(VideoQuery query) {
        query.setNotAccountId(Boolean.FALSE.equals(query.getOneself()) ? SecurityUtils.getAccountId() : null);
        return videoDAO.selectList(videoDAO.getLw(query));
    }

    @Override
    public VideoDTO detail(VideoQuery videoQuery) {
        return TransferUtils.transfer(getOne(videoDAO, videoDAO.getLw(videoQuery)), VideoDTO.class);
    }

    @Override
    public List<RecommendGroupEnum> currentRecommendGroups() {
        return RecommendGroupsCheckUtil.getRecommendGroups(SecurityUtils.getIdentity());
    }

    @Override
    public List<VideoRes> likeVideoList(VideoQuery query) {
        return new ArrayList<>();
    }
}
