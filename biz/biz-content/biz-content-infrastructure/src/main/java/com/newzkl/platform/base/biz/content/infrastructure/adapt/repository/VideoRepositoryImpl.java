package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.VideoDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.VideoDO;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.RecommendGroupEnum;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.res.VideoRes;
import com.newzkl.platform.base.biz.content.model.util.RecommendGroupsCheckUtil;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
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
    public void save(VideoReq req) {
        VideoDO videoDO = TransferUtils.transfer(req, VideoDO::new);
        videoDO.setIsVisible(CommonEnum.YesOrNo.YES);
        videoDAO.insert(videoDO);
    }

    @Override
    public void deleteById(Long id) {
        videoDAO.deleteById(id);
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

    @Override
    public List<VideoRes> listVideoResForMember(VideoQuery query) {
        if (AccountEnum.Identity.MEMBER.equals(SecurityUtils.getIdentity())) {
            query.setIsVisible(CommonEnum.YesOrNo.YES);
        }
        return TransferUtils.transfers(listByQuery(query), VideoRes::new);
    }

    /**
     * 按列表条件查询视频
     *
     * <p>{@code oneself} 为 false 时取当前登录账号 ID, 由 DAO 追加排除条件</p>
     *
     * @param query 列表查询条件
     * @return 视频数据对象列表
     */
    private List<VideoDO> listByQuery(VideoQuery query) {
        query.setNotAccountId(Boolean.FALSE.equals(query.getOneself()) ? SecurityUtils.getAccountId() : null);
        return videoDAO.selectList(videoDAO.getLw(query));
    }

    @Override
    public VideoDTO getById(Long id) {
        return TransferUtils.transfer(videoDAO.selectById(id), VideoDTO.class);
    }

    @Override
    public VideoDTO getVideoByIdForView(Long id) {
        boolean isVisibleHack = AccountEnum.Identity.MEMBER.equals(SecurityUtils.getIdentity());
        VideoDO videoDO = videoDAO.selectById(id);
        ThrowsException.isTrue(videoDO == null || (isVisibleHack && Integer.valueOf(0).equals(videoDO.getIsVisible())), BaseErrorCode.NODATA, "视频");
        return TransferUtils.transfer(videoDO, VideoDTO::new);
    }

    @Override
    public List<RecommendGroupEnum> currentRecommendGroups() {
        return RecommendGroupsCheckUtil.getRecommendGroups(SecurityUtils.getIdentity());
    }

    @Override
    public List<VideoRes> likeVideoList(VideoQuery query) {
        return new ArrayList<>();
    }

    @Override
    public List<VideoRes> userIssueVideoList(VideoQuery query) {
        query.setIsVisible(CommonEnum.YesOrNo.YES);
        query.setNotAccountId(Boolean.FALSE.equals(query.getOneself()) ? SecurityUtils.getAccountId() : null);
        Page<VideoDO> page = videoDAO.selectPage(RepositorySupport.page(query), videoDAO.getLw(query));
        return TransferUtils.transfers(page.getRecords(), VideoRes::new);
    }

    @Override
    public VideoDTO findByGoodsId(Long goodsId) {
        VideoQuery videoQuery = new VideoQuery();
        videoQuery.setGoodsId(goodsId);
        VideoDO videoDO = videoDAO.selectOne(videoDAO.getLw(videoQuery));
        return videoDO == null ? null : TransferUtils.transfer(videoDO, VideoDTO::new);
    }

    @Override
    public VideoDTO saveAndReturn(VideoDTO video) {
        VideoDO videoDO = TransferUtils.transfer(video, VideoDO::new);
        videoDAO.insert(videoDO);
        return TransferUtils.transfer(videoDO, VideoDTO::new);
    }
}
