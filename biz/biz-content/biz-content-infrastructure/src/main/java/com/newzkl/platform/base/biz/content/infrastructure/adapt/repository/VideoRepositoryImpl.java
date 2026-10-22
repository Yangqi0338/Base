package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.VideoDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.VideoDO;
import com.newzkl.platform.base.biz.content.model.enums.RecommendGroupEnum;
import com.newzkl.platform.base.biz.content.model.video.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.video.query.VideoPageQuery;
import com.newzkl.platform.base.biz.content.model.video.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.video.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.video.res.VideoRes;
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
 * <p>迁移自旧 {@code com.zkl.scm.admin.infrastructure.repository.VideoRepositoryImpl}。</p>
 *
 * <p><b>TODO[cross-domain] 跨域降级</b>: 旧实现注入 {@code IStoreTargetInteractionFacade}
 * (商品域, 取点赞/分享数) 与 {@code IInteractionFacade}(用户域, 取点赞记录分页)。Base 现无这两个
 * facade 且 {@code biz-content} 不依赖跨域模块, 故:</p>
 * <ul>
 *   <li>{@code buildLikeNumAndSharesNum} 逻辑移除, 出参 {@code likeNum}/{@code shareNum} 不再填充;</li>
 *   <li>{@code likeVideoList} 无法获取用户点赞记录, 返回空列表(保持契约结构)。</li>
 * </ul>
 * <p>旧分页 SQL 的跨库 JOIN 已去除, 改由 {@code VideoDAO} 的 default getLw 方法等价条件重写。</p>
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
    public Page<VideoRes> getVideoPage(VideoPageQuery query) {
        // 旧: videoDAO.selectVideoPage 跨库 JOIN 取互动数, Base 分库不可用, 改纯条件重写; 互动数走跨域降级
        Page<VideoDO> page = videoDAO.selectPage(RepositorySupport.page(query),
                videoDAO.getLw(toListQuery(query, true)));
        return TransferUtils.transferPage(page, VideoRes.class);
    }

    @Override
    public List<VideoDTO> getVideoList(VideoQuery query) {
        // 旧: buildLikeNumAndSharesNum 填充点赞/分享数(跨域降级, 暂不填充)
        return TransferUtils.transfers(listByQuery(query), VideoDTO::new);
    }

    @Override
    public List<VideoRes> listVideoResForMember(VideoQuery query) {
        // 旧 domain 层: C端角色(MEMBER)仅可见 isVisible=1, 角色判断下沉至此
        if (AccountEnum.Identity.MEMBER.equals(SecurityUtils.getIdentity())) {
            query.setIsVisible(1);
        }
        // 旧: buildLikeNumAndSharesNum 填充点赞/分享数(跨域降级, 暂不填充)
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
        query.setAccountId(Boolean.FALSE.equals(query.getOneself()) ? SecurityUtils.getAccountId() : null);
        return videoDAO.selectList(videoDAO.getLw(query));
    }

    /**
     * 由分页查询构造列表查询条件
     *
     * <p>分页与用户发布列表共用同一套过滤字段, 但用户发布列表原实现不含创建时间区间条件,
     * 故以 {@code withCreateTime} 区分是否搬运区间字段。</p>
     *
     * @param query          分页查询条件
     * @param withCreateTime 是否搬运创建时间区间
     * @return 列表查询条件
     */
    private static VideoQuery toListQuery(VideoPageQuery query, boolean withCreateTime) {
        VideoQuery listQuery = new VideoQuery();
        listQuery.setName(query.getName());
        listQuery.setIsVisible(query.getIsVisible());
        listQuery.setCategoryId(query.getCategoryId());
        listQuery.setIssuerId(query.getIssuerId());
        listQuery.setIssuerIds(query.getIssuerIds());
        if (withCreateTime) {
            listQuery.setCreateTimeL(query.getCreateTimeL());
            listQuery.setCreateTimeR(query.getCreateTimeR());
        }
        return listQuery;
    }

    @Override
    public VideoDTO getById(Long id) {
        return TransferUtils.transfer(videoDAO.selectById(id), VideoDTO.class);
    }

    @Override
    public VideoDTO getVideoByIdForView(Long id) {
        // 旧 domain 层: C端角色(MEMBER)访问不可见视频抛异常, 角色判断下沉至此
        boolean isVisibleHack = AccountEnum.Identity.MEMBER.equals(SecurityUtils.getIdentity());
        VideoDO videoDO = videoDAO.selectById(id);
        // 旧: CommonEnum.Switch.OFF.getCode() 判不可见, Base 无 CommonEnum.Switch, 用字面量 0
        if (videoDO == null || (isVisibleHack && Integer.valueOf(0).equals(videoDO.getIsVisible()))) {
            ThrowsException.exception(BaseErrorCode.NODATA, "视频");
        }
        return TransferUtils.transfer(videoDO, VideoDTO::new);
    }

    @Override
    public List<RecommendGroupEnum> currentRecommendGroups() {
        // 旧 domain: RecommendGroupsCheckUtil.getRecommendGroups(SecurityUtils.getIdentity())
        // 贴 Base 范本改用 getRoleId(), 语义一致(角色ID)
        return RecommendGroupsCheckUtil.getRecommendGroups(SecurityUtils.getIdentity());
    }

    @Override
    public List<VideoRes> likeVideoList(VideoPageQuery query) {
        // 旧实现依赖 IInteractionFacade.getUserInteractionsPage 分页取用户点赞记录, 再回查视频。
        // Base 无用户域交互 facade, 无法获取点赞记录, 返回空列表保持契约结构。
        // TODO[cross-domain]: 待用户域交互查询接入后, 恢复"点赞记录分页 -> 按 targetId 回查视频"逻辑。
        return new ArrayList<>();
    }

    @Override
    public List<VideoRes> userIssueVideoList(VideoPageQuery query) {
        // 旧: selectVideoPage 跨库 JOIN, 改纯条件分页; 只查可见视频
        query.setIsVisible(1);
        Page<VideoDO> page = videoDAO.selectPage(RepositorySupport.page(query),
                videoDAO.getLw(toListQuery(query, false)));
        // 旧: buildLikeNumAndSharesNum 填充点赞/分享数(跨域降级, 暂不填充)
        return TransferUtils.transfers(page.getRecords(), VideoRes::new);
    }
}
