package com.newzkl.platform.base.biz.content.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.InteractionApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.VideoInteractionSummaryRes;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoCategoryRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.domain.service.VideoDomain;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import com.newzkl.platform.base.biz.content.model.req.VideoReq;
import com.newzkl.platform.base.biz.content.model.res.VideoRes;
import com.newzkl.platform.base.biz.content.model.vo.RecommendVideoVO;
import com.newzkl.platform.base.biz.content.model.entity.VideoCategory;
import com.newzkl.platform.base.biz.content.model.res.VideoCategoryRes;
import com.newzkl.platform.base.biz.content.model.vo.VideoCategoryWeightVO;
import cn.hutool.core.bean.BeanUtil;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 视频领域服务实现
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
    private final StoreGoodsApi storeGoodsApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createVideo(VideoReq req) {
        // 检查分类是否存在
        ThrowsException.isTrue(videoCategoryRepository.getById(req.getCategoryId()) == null, BaseErrorCode.NODATA, "分类");

        videoRepository.save(req);

        // 更新分类视频数量
        videoCategoryRepository.updateVideoCount(req.getCategoryId(), 1);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVideo(VideoReq req) {
        VideoQuery videoQuery = new VideoQuery();
        videoQuery.setId(req.getId());
        VideoDTO oldVideoDTO = videoRepository.detail(videoQuery);

        videoRepository.update(req);

        if (req.getCategoryId() != null && !ObjectUtil.equal(oldVideoDTO.getCategoryId(), req.getCategoryId())) {
            // 更新分类视频数量
            videoCategoryRepository.updateVideoCount(oldVideoDTO.getCategoryId(), -1);
            videoCategoryRepository.updateVideoCount(req.getCategoryId(), 1);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteVideo(Long id) {
        VideoQuery videoQuery = new VideoQuery();
        videoQuery.setId(id);
        VideoDTO oldVideoDTO = videoRepository.detail(videoQuery);
        videoRepository.deleteById(id);
        // 更新分类视频数量
        videoCategoryRepository.updateVideoCount(oldVideoDTO.getCategoryId(), -1);
    }

    @Override
    public Page<VideoRes> getVideoPage(VideoQuery query) {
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

        fillVideoFollowAndLikeStatus(videoPage.getRecords());
        fillVideoInteractionSummary(videoPage.getRecords());

        return videoPage;
    }

    @Override
    public List<VideoRes> getVideoList(VideoQuery query) {
        if (AccountEnum.Identity.MEMBER.equals(SecurityUtils.getIdentity())) {
            query.setIsVisible(CommonEnum.YesOrNo.YES);
        }
        List<VideoRes> result = TransferUtils.transfers(videoRepository.getVideoList(query), VideoRes.class);
        if (CollUtil.isEmpty(result)) {
            return result;
        }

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
        fillVideoInteractionSummary(result);
        return result;
    }

    @Override
    public VideoRes getVideoById(Long id) {
        VideoQuery videoQuery = new VideoQuery();
        videoQuery.setId(id);
        if (AccountEnum.Identity.MEMBER == SecurityUtils.getIdentity()) {
            videoQuery.setIsVisible(CommonEnum.YesOrNo.YES);
        }
        VideoDTO videoDTO = videoRepository.detail(videoQuery);
        VideoRes videoRes = BeanUtil.copyProperties(videoDTO, VideoRes.class);
        VideoCategory category = videoCategoryRepository.getById(videoRes.getCategoryId());
        if (category != null) {
            videoRes.setCategoryName(category.getName());
        }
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
        List<VideoDTO> allVideoDTOS = new ArrayList<>();
        for (VideoCategoryRes category : categoryList) {
            VideoQuery query = new VideoQuery();
            query.setCategoryId(category.getId());
            query.setLimit(map.get(category.getId()).getWeight()); // 只查询需要的数量
            query.setRandom(true); // 随机获取
            query.setIsVisible(CommonEnum.YesOrNo.YES);
            query.setState(VideoEnum.State.NORMAL);
            query.setOneself(false);
            List<VideoDTO> videoDTOS = videoRepository.getVideoList(query);
            allVideoDTOS.addAll(videoDTOS);
        }

        // 如果没有视频, 直接返回空列表
        if (allVideoDTOS.isEmpty()) {
            return new ArrayList<>();
        }

        // 随机排序所有选中的视频
        Collections.shuffle(allVideoDTOS);

        // 转换为 RecommendVideoVO
        List<RecommendVideoVO> recommendList = BeanUtil.copyToList(allVideoDTOS, RecommendVideoVO.class);
        fillStoreGoodsForRecommend(recommendList, allVideoDTOS);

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
        fillActionCountForRecommend(recommendList);
        return recommendList;
    }

    private void fillStoreGoodsForRecommend(List<RecommendVideoVO> recommendList, List<VideoDTO> videos) {
        Map<Long, Long> storeGoodsIdByVideoId = videos.stream()
                .filter(video -> video.getType() == VideoEnum.Type.GOODS_VIDEO)
                .filter(video -> video.getGoodsId() != null)
                .collect(Collectors.toMap(VideoDTO::getId, VideoDTO::getGoodsId,
                        (existing, replacement) -> existing));
        if (storeGoodsIdByVideoId.isEmpty()) {
            return;
        }

        List<Long> storeGoodsIdList = storeGoodsIdByVideoId.values().stream()
                .distinct()
                .collect(Collectors.toList());
        List<StoreGoodsDetailRpcVO> storeGoodsList = storeGoodsApi.listByIds(storeGoodsIdList);
        if (CollUtil.isEmpty(storeGoodsList)) {
            return;
        }
        Map<Long, StoreGoodsDetailRpcVO> storeGoodsMap = storeGoodsList.stream()
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getId, storeGoods -> storeGoods,
                        (existing, replacement) -> existing));
        recommendList.forEach(video -> {
            Long storeGoodsId = storeGoodsIdByVideoId.get(video.getId());
            if (storeGoodsId != null) {
                video.setStoreGoods(storeGoodsMap.get(storeGoodsId));
            }
        });
    }

    @Override
    public Page<VideoRes> getFollowingVideoPage(VideoQuery query) {
        // 未登录用户无关注关系, 直接返回空分页(与 fillFollowStatusForRecommend 的未登录语义一致)
        Long currentUserId = SecurityUtils.getAccountId();
        if (currentUserId == null) {
            return new Page<>(query.getPageNo(), query.getPageSize());
        }

        Set<Long> followedIds = interactionApi.batchIsFollowed(currentUserId);
        if (CollUtil.isEmpty(followedIds)) {
            return new Page<>(query.getPageNo(), query.getPageSize());
        }

        query.setIssuerIds(new ArrayList<>(followedIds));
        // 只查询可见视频(与旧实现一致)
        query.setIsVisible(CommonEnum.YesOrNo.YES);
        // 复用 getVideoPage 的分页查询与分类名/发布人昵称头像填充
        Page<VideoRes> videoPage = getVideoPage(query);

        // 随机打乱当前页记录(仅页内乱序, 不影响 total/pages)
        Collections.shuffle(videoPage.getRecords());
        return videoPage;
    }

    @Override
    public List<VideoRes> likeVideoList(VideoQuery query) {
        return videoRepository.likeVideoList(query);
    }

    @Override
    public List<VideoRes> userIssueVideoList(VideoQuery query) {
        query.setIsVisible(CommonEnum.YesOrNo.YES);
        List<VideoRes> list = TransferUtils.transfers(videoRepository.getVideoList(query), VideoRes.class);
        if (CollUtil.isNotEmpty(list)) {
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
            fillVideoFollowAndLikeStatus(list);
            fillVideoInteractionSummary(list);
        }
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
     * 填充视频关注和点赞状态（VideoRes）
     */
    private void fillVideoFollowAndLikeStatus(List<VideoRes> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        Long currentUserId = SecurityUtils.getAccountId();
        if (currentUserId == null) {
            records.forEach(video -> {
                video.setIsFollowed(false);
                video.setIsLike(false);
            });
            return;
        }

        Set<Long> followedIds = interactionApi.batchIsFollowed(currentUserId);
        Set<Long> likeIds = interactionApi.batchVideoIsLike(currentUserId);
        records.forEach(video -> {
            video.setIsFollowed(video.getIssuerId() != null && followedIds.contains(video.getIssuerId()));
            video.setIsLike(likeIds.contains(video.getId()));
        });
    }

    /**
     * 填充视频点赞数与分享数（VideoRes）
     */
    private void fillVideoInteractionSummary(List<VideoRes> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        Map<Long, VideoInteractionSummaryRes> summaryMap = loadVideoInteractionSummary(records.stream()
                .map(VideoRes::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList()));
        records.forEach(video -> {
            VideoInteractionSummaryRes summary = summaryMap.get(video.getId());
            video.setLikeNum(summary == null ? 0 : summary.getLikeNum());
            video.setShareNum(summary == null ? 0 : summary.getShareNum());
        });
    }

    private Map<Long, VideoInteractionSummaryRes> loadVideoInteractionSummary(List<Long> videoIds) {
        if (CollUtil.isEmpty(videoIds)) {
            return Collections.emptyMap();
        }
        return interactionApi.videoInteractionSummary(videoIds);
    }

    /**
     * 填充关注和点赞状态（RecommendVideoVO）
     */
    private void fillFollowStatusForRecommend(List<RecommendVideoVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Long currentUserId = SecurityUtils.getAccountId();
        if (currentUserId == null) {
            // 未登录用户，全部设置为未关注/未点赞
            records.forEach(video -> {
                video.setIsFollowed(false);
                video.setIsLike(false);
            });
            return;
        }

        // 批量查询关注状态
        Set<Long> followedIds = interactionApi.batchIsFollowed(currentUserId);
        // 当前用户是否已点赞集合
        Set<Long> likeIds = interactionApi.batchVideoIsLike(currentUserId);

        // 填充关注状态(关注集合是已关注用户ID, 与发布人ID比对)
        records.forEach(video -> {
            video.setIsFollowed(followedIds.contains(video.getIssuerId()));
            video.setIsFollowed(video.getIssuerId() != null && followedIds.contains(video.getIssuerId()));
            video.setIsLike(likeIds.contains(video.getId()));
        });
    }

    /**
     * 填充推荐视频的点赞数/分享数 (互动域分组计数, 无记录补 0)
     */
    private void fillActionCountForRecommend(List<RecommendVideoVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> videoIds = records.stream()
                .map(RecommendVideoVO::getId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Integer> likeCountMap = interactionApi.countVideoAction(InteractionEnum.ActionTypeEnum.LIKE, videoIds);
        Map<Long, Integer> shareCountMap = interactionApi.countVideoAction(InteractionEnum.ActionTypeEnum.SHARE, videoIds);
        records.forEach(video -> {
            video.setLikeNum(likeCountMap.getOrDefault(video.getId(), 0));
            video.setShareNum(shareCountMap.getOrDefault(video.getId(), 0));
        });
    }
}
