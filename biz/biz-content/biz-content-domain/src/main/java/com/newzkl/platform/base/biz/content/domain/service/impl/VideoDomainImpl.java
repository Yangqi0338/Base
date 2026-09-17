package com.newzkl.platform.base.biz.content.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.InteractionApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoCategoryRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.domain.service.VideoDomain;
import com.newzkl.platform.base.biz.content.model.video.entity.Video;
import com.newzkl.platform.base.biz.content.model.video.query.VideoPageQuery;
import com.newzkl.platform.base.biz.content.model.video.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.video.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.video.res.VideoRes;
import com.newzkl.platform.base.biz.content.model.video.vo.RecommendVideoVO;
import com.newzkl.platform.base.biz.content.model.videocategory.entity.VideoCategory;
import com.newzkl.platform.base.biz.content.model.videocategory.res.VideoCategoryRes;
import com.newzkl.platform.base.biz.content.model.videocategory.vo.VideoCategoryWeightVO;
import cn.hutool.core.bean.BeanUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 视频领域服务实现
 *
 * <p>迁移自旧 {@code com.zkl.scm.admin.domain.contentManage.service.impl.IVideoDomainImpl}, 去 I 前缀。</p>
 *
 * <p><b>TODO[cross-domain] 跨域降级</b>: 旧实现注入 3 个 Dubbo facade——
 * {@code IUserFollowFacade}(关注关系)、{@code IAccountFacade}(发布人昵称头像)、
 * {@code IInteractionFacade}(点赞状态)。Base 现无这些 facade 且 {@code biz-content} 不依赖跨域模块, 故:</p>
 * <ul>
 *   <li>发布人昵称头像改由 {@link AccountApi#listAccountByIds} 批量填充(对应旧 {@code IAccountFacade}
 *       的 {@code fillIssuerNickname} 系列), 已在 {@code getVideoPage}/{@code getVideoList}/
 *       {@code getVideoById}/{@code getRecommendList}/{@code userIssueVideoList} 中填充
 *       {@code issuer}/{@code issuerImg};</li>
 *   <li>{@code fillFollowAndLikeStatus}/{@code fillFollowStatusForRecommend} 等关注/点赞填充移除,
 *       出参 {@code isFollowed}/{@code isLike} 不再填充;</li>
 *   <li>{@code getFollowingVideoPage} 经 {@link InteractionApi#batchIsFollowed}(用户域关注 facade)
 *       取关注列表, 再按 {@code issuerIds} 分页查询视频并随机打乱;</li>
 *   <li>{@code likeVideoList} 委托仓储, 仓储已降级返回空列表。</li>
 * </ul>
 * <p>核心 CRUD、分类名填充、推荐分类按权重取数逻辑保留。</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class VideoDomainImpl implements VideoDomain {

    private final VideoRepository videoRepository;

    private final VideoCategoryRepository videoCategoryRepository;

    private final AccountApi accountApi;
    private final InteractionApi interactionApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createVideo(VideoReq req) {
        // 检查分类是否存在
        if (videoCategoryRepository.getById(req.getCategoryId()) == null) {
            ThrowsException.exception(BaseErrorCode.NODATA, "分类");
        }

        videoRepository.save(req);

        // 更新分类视频数量
        videoCategoryRepository.updateVideoCount(req.getCategoryId(), 1);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVideo(VideoReq req) {
        Video oldVideo = videoRepository.getById(req.getId());

        videoRepository.update(req);

        if (req.getCategoryId() != null && !ObjectUtil.equal(oldVideo.getCategoryId(), req.getCategoryId())) {
            // 更新分类视频数量
            videoCategoryRepository.updateVideoCount(oldVideo.getCategoryId(), -1);
            videoCategoryRepository.updateVideoCount(req.getCategoryId(), 1);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteVideo(Long id) {
        Video oldVideo = videoRepository.getById(id);
        videoRepository.deleteById(id);
        // 更新分类视频数量
        videoCategoryRepository.updateVideoCount(oldVideo.getCategoryId(), -1);
    }

    @Override
    public Page<VideoRes> getVideoPage(VideoPageQuery query) {
        Page<VideoRes> videoPage = videoRepository.getVideoPage(query);

        // 如果分页结果为空, 直接返回
        if (videoPage.getRecords().isEmpty()) {
            return videoPage;
        }

        // 收集所有分类ID(去重)
        List<Long> categoryIds = videoPage.getRecords().stream()
                .map(VideoRes::getCategoryId)
                .distinct()
                .collect(Collectors.toList());

        // 批量查询分类并构建映射
        Map<Long, VideoCategory> categoryMap = videoCategoryRepository.getByIdList(categoryIds).stream()
                .collect(Collectors.toMap(
                        VideoCategory::getId,
                        category -> category,
                        (existing, replacement) -> existing
                ));

        // 用户账户信息(发布人昵称头像)
        Map<Long, AccountGroupVO> accountMap = listAccountMap(videoPage.getRecords().stream()
                .map(VideoRes::getIssuerId)
                .distinct()
                .collect(Collectors.toList()));

        // 填充分类名称,用户昵称头像
        videoPage.getRecords().forEach(video -> {
            VideoCategory category = categoryMap.get(video.getCategoryId());
            if (category != null) {
                video.setCategoryName(category.getName());
            }
            AccountGroupVO accountGroupVO = accountMap.get(video.getIssuerId());
            if (accountGroupVO != null) {
                video.setIssuer(accountGroupVO.getNickname());
                video.setIssuerImg(accountGroupVO.getHead());
            }
        });

        return videoPage;
    }

    @Override
    public List<VideoRes> getVideoList(VideoQuery query) {
        // 旧 domain 层角色可见性判断(MEMBER 仅看 isVisible=1) 与出参转换下沉至仓储, 见 listVideoResForMember
        List<VideoRes> result = videoRepository.listVideoResForMember(query);
        if (CollUtil.isEmpty(result)) {
            return result;
        }

        // 填充发布人昵称头像(参考 getVideoPage, 旧 fillIssuerNickname)
        Map<Long, AccountGroupVO> accountMap = listAccountMap(result.stream()
                .map(VideoRes::getIssuerId)
                .distinct()
                .collect(Collectors.toList()));
        result.forEach(video -> {
            AccountGroupVO accountGroupVO = accountMap.get(video.getIssuerId());
            if (accountGroupVO != null) {
                video.setIssuer(accountGroupVO.getNickname());
                video.setIssuerImg(accountGroupVO.getHead());
            }
        });
        return result;
    }

    @Override
    public VideoRes getVideoById(Long id) {
        // 旧 domain 层角色可见性校验下沉至仓储 getVideoByIdForView
        Video video = videoRepository.getVideoByIdForView(id);
        VideoRes videoRes = BeanUtil.copyProperties(video, VideoRes.class);
        VideoCategory category = videoCategoryRepository.getById(videoRes.getCategoryId());
        if (category != null) {
            videoRes.setCategoryName(category.getName());
        }
        // 填充发布人昵称头像(参考 getVideoPage, 旧 fillIssuerNicknameSingle)
        if (videoRes.getIssuerId() != null) {
            Map<Long, AccountGroupVO> accountMap = listAccountMap(Collections.singletonList(videoRes.getIssuerId()));
            AccountGroupVO accountGroupVO = accountMap.get(videoRes.getIssuerId());
            if (accountGroupVO != null) {
                videoRes.setIssuer(accountGroupVO.getNickname());
                videoRes.setIssuerImg(accountGroupVO.getHead());
            }
        }
        return videoRes;
    }

    @Override
    public List<RecommendVideoVO> getRecommendList() {
        // 获取所有的视频分类(旧传 SecurityUtils.getIdentity(), 角色->推荐人群下沉至仓储 currentRecommendGroups)
        List<VideoCategoryRes> categoryList = videoCategoryRepository.getCategoryList(
                videoRepository.currentRecommendGroups());

        if (categoryList.isEmpty()) {
            return new ArrayList<>();
        }

        // 获取每个分类应该获取的视频数量
        List<VideoCategoryWeightVO> categoryWeightList = videoCategoryRepository.getCategoryWeightList();
        Map<Long, VideoCategoryWeightVO> map = categoryWeightList.stream()
                .collect(Collectors.toMap(VideoCategoryWeightVO::getId, videoCategoryWeight -> videoCategoryWeight));

        // 从每个分类中随机获取对应数量的视频
        List<Video> allVideos = new ArrayList<>();
        for (VideoCategoryRes category : categoryList) {
            VideoQuery query = new VideoQuery();
            query.setCategoryId(category.getId());
            query.setLimit(map.get(category.getId()).getWeight()); // 只查询需要的数量
            query.setRandom(true); // 随机获取
            query.setIsVisible(1);
            query.setOneself(false);
            List<Video> videos = videoRepository.getVideoList(query);
            allVideos.addAll(videos);
        }

        // 如果没有视频, 直接返回空列表
        if (allVideos.isEmpty()) {
            return new ArrayList<>();
        }

        // 随机排序所有选中的视频
        Collections.shuffle(allVideos);

        // 转换为 RecommendVideoVO
        List<RecommendVideoVO> recommendList = BeanUtil.copyToList(allVideos, RecommendVideoVO.class);

        // 填充发布人昵称头像(参考 getVideoPage, 旧 fillIssuerNicknameForRecommend)
        Map<Long, AccountGroupVO> accountMap = listAccountMap(recommendList.stream()
                .map(RecommendVideoVO::getIssuerId)
                .distinct()
                .collect(Collectors.toList()));
        recommendList.forEach(video -> {
            AccountGroupVO accountGroupVO = accountMap.get(video.getIssuerId());
            if (accountGroupVO != null) {
                video.setIssuer(accountGroupVO.getNickname());
                video.setIssuerImg(accountGroupVO.getHead());
            }
        });
        fillFollowStatusForRecommend(recommendList);
        return recommendList;
    }

    @Override
    public Page<VideoRes> getFollowingVideoPage(VideoPageQuery query) {
        // 未登录用户无关注关系, 直接返回空分页(与 fillFollowStatusForRecommend 的未登录语义一致)
        Long currentUserId = SecurityUtils.getAccountId();
        if (currentUserId == null) {
            return new Page<>();
        }

        // 经用户域 facade 取当前用户关注的人的ID集合, 空集合时跳过视频查询
        Set<Long> followedIds = interactionApi.batchIsFollowed(currentUserId);
        if (CollUtil.isEmpty(followedIds)) {
            return new Page<>();
        }

        query.setIssuerIds(new ArrayList<>(followedIds));
        // 复用 getVideoPage 的分页查询与分类名/发布人昵称头像填充
        Page<VideoRes> videoPage = getVideoPage(query);

        // 随机打乱当前页记录(仅页内乱序, 不影响 total/pages)
        Collections.shuffle(videoPage.getRecords());
        return videoPage;
    }

    @Override
    public List<VideoRes> likeVideoList(VideoPageQuery query) {
        // 仓储层已跨域降级返回空列表(依赖 IInteractionFacade 取用户点赞记录)
        return videoRepository.likeVideoList(query);
    }

    @Override
    public List<VideoRes> userIssueVideoList(VideoPageQuery query) {
        List<VideoRes> list = videoRepository.userIssueVideoList(query);
        if (CollUtil.isNotEmpty(list)) {
            // 填充发布人昵称头像(参考 getVideoPage, 旧 fillIssuerNickname)
            Map<Long, AccountGroupVO> accountMap = listAccountMap(list.stream()
                    .map(VideoRes::getIssuerId)
                    .distinct()
                    .collect(Collectors.toList()));
            list.forEach(video -> {
                AccountGroupVO accountGroupVO = accountMap.get(video.getIssuerId());
                if (accountGroupVO != null) {
                    video.setIssuer(accountGroupVO.getNickname());
                    video.setIssuerImg(accountGroupVO.getHead());
                }
            });
        }
        // TODO[cross-domain]: 旧此处 fillFollowAndLikeStatus 填关注/点赞状态,
        // 依赖 IUserFollowFacade/IInteractionFacade, Base 无对应 facade, 暂不填充。
        return list;
    }


    /**
     * 按发布人ID批量查询账户, 构建 ID -> 账户信息映射(昵称/头像)。
     * 账户ID为空或查询结果为空时返回空 Map, 与 getVideoPage 的填充逻辑一致。
     */
    private Map<Long, AccountGroupVO> listAccountMap(List<Long> accountIds) {
        if (CollUtil.isEmpty(accountIds)) return Collections.emptyMap();

        return accountApi.listAccountByIds(accountIds).stream()
                .collect(Collectors.toMap(AccountGroupVO::getId, account -> account,
                        (existing, replacement) -> existing));
    }

    /**
     * 填充关注和点赞状态（VideoRes）
     */
    private void fillFollowStatusForRecommend(List<RecommendVideoVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Long currentUserId = SecurityUtils.getAccountId();
        if (currentUserId == null) {
            // 未登录用户，全部设置为未关注
            records.forEach(video -> video.setIsFollowed(false));
            return;
        }

        // 批量查询关注状态
        Set<Long> followedIds = interactionApi.batchIsFollowed(currentUserId);
        // 当前用户是否已点赞集合
        Set<Long> likeIds = interactionApi.batchVideoIsLike(currentUserId);

        // 填充关注状态
        records.forEach(video -> {
            video.setIsFollowed(followedIds.contains(video.getId()));
            video.setIsLike(likeIds.contains(video.getId()));
        });
    }
}
