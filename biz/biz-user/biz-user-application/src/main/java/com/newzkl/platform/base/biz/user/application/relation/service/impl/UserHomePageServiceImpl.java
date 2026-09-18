package com.newzkl.platform.base.biz.user.application.relation.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.user.application.relation.service.UserHomePageService;
import com.newzkl.platform.base.biz.user.domain.adapt.api.*;
import com.newzkl.platform.base.biz.user.domain.adapt.repository.UserFollowRepository;
import com.newzkl.platform.base.biz.user.domain.adapt.repository.UserInteractionRepository;
import com.newzkl.platform.base.biz.user.model.relation.res.UserHomePageRes;
import com.newzkl.platform.base.common.ddd.facade.DistributionRandomRpcVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户个人主页应用服务实现
 *
 * <p>串行编排: 会员资料(biz-account) → 关注三项(本域) → 获赞数(本域) → 门店 + 门店随机铺货
 * (biz-store / biz-market), 全部跨域调用经本域出站端口。</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserHomePageServiceImpl implements UserHomePageService {

    /**
     * 门店商品卡返回条数
     */
    private static final int GOODS_LIMIT = 3;

    private final MemberBriefApi memberBriefApi;

    private final StoreBriefApi storeBriefApi;

    private final StoreGoodsApi storeGoodsApi;

    private final UserFollowRepository userFollowRepository;

    private final UserInteractionRepository userInteractionRepository;

    @Override
    public UserHomePageRes getUserHomePage(Long userId, Long currentUserId) {
        UserHomePageRes res = new UserHomePageRes();
        res.setUserId(userId);
        // 先赋默认值, 避免未命中分支时 Boolean/Integer 序列化成 null 与旧契约不符
        res.setHasStore(false);
        res.setIsFollowed(false);
        res.setLikeCount(0);

        // 1. 会员资料 (biz-account)
        MemberBriefVO member = memberBriefApi.memberBrief(userId);
        if (member != null) {
            res.setNickname(member.getNickname());
            res.setHead(member.getHead());
            res.setBackgroundImg(member.getBackgroundImg());
        }

        // 2. 关注关系三项 (本域)
        res.setFollowingCount(userFollowRepository.countFollowing(userId));
        res.setFollowerCount(userFollowRepository.countFollower(userId));
        if (currentUserId != null && !currentUserId.equals(userId)) {
            res.setIsFollowed(userFollowRepository.isFollowed(currentUserId, userId));
        }

        // 3. 获赞数 (本域) todo 暂无
        res.setLikeCount(0);

        // 4. 门店 + 门店随机铺货 (biz-store / biz-market)
        StoreBriefVO store = storeBriefApi.storeByChannelId(userId);
        if (store == null || store.getId() == null) {
            return res;
        }
        res.setHasStore(true);
        UserHomePageRes.StoreInfo storeInfo = new UserHomePageRes.StoreInfo();
        storeInfo.setStoreId(store.getId());
        storeInfo.setStoreName(store.getName());
        storeInfo.setStoreLogo(store.getLogo());

        List<DistributionRandomRpcVO> goods = storeGoodsApi
                .queryRandomDistributionByStoreIdList(List.of(store.getId()), GOODS_LIMIT)
                .get(store.getId());
        if (CollUtil.isNotEmpty(goods)) {
            storeInfo.setGoodsList(goods.stream().map(item -> {
                UserHomePageRes.GoodsInfo info = new UserHomePageRes.GoodsInfo();
                info.setDistributionId(item.getId());
                info.setGoodsId(item.getGoodsId());
                info.setName(item.getName());
                info.setImg(item.getImg());
                info.setSellPrice(item.getSellPrice());
                return info;
            }).collect(Collectors.toList()));
        }
        res.setStoreInfo(storeInfo);
        return res;
    }
}