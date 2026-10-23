package com.newzkl.platform.base.biz.content.action.controller;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.BannerRepository;
import com.newzkl.platform.base.biz.content.domain.service.impl.BannerDomainImpl;
import com.newzkl.platform.base.biz.content.model.banner.entity.BannerDTO;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerJumpType;
import com.newzkl.platform.base.biz.content.model.banner.req.BannerReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 轮播图启用数量上限回归
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class BannerDomainTest {

    /**
     * 轮播图仓储
     */
    @Mock
    private BannerRepository bannerRepository;

    /**
     * 被测轮播图领域服务
     */
    @InjectMocks
    private BannerDomainImpl bannerDomain;

    @Test
    void createRejectsEnabledBannerBeyondLimit() {
        when(bannerRepository.countEnabled(BannerBizType.LECTURER_COURSE, null)).thenReturn(5);

        assertThatThrownBy(() -> bannerDomain.createBanner(request(), 5))
                .isInstanceOf(PlatformException.class)
                .hasMessageContaining("启用轮播图数量已达上限");

        verify(bannerRepository, never()).save(any());
    }

    @Test
    void createAllowsDisabledBannerBeyondLimit() {
        BannerReq req = request();
        req.setIsEnabled(CommonEnum.YesOrNo.NO);

        bannerDomain.createBanner(req, 5);

        verify(bannerRepository).save(any());
    }

    @Test
    void updateExcludesCurrentBannerFromLimitCount() {
        BannerReq req = request();
        req.setId(9L);
        when(bannerRepository.getById(9L)).thenReturn(existing());
        when(bannerRepository.countEnabled(BannerBizType.LECTURER_COURSE, 9L)).thenReturn(5);

        assertThatThrownBy(() -> bannerDomain.updateBanner(req, 5))
                .isInstanceOf(PlatformException.class)
                .hasMessageContaining("启用轮播图数量已达上限");

        verify(bannerRepository, never()).update(any());
    }

    /**
     * 构造启用状态的轮播图入参
     *
     * @return 轮播图入参
     */
    private BannerReq request() {
        BannerReq req = new BannerReq();
        req.setBizType(BannerBizType.LECTURER_COURSE);
        req.setImageUrl("https://cdn.example.com/banner.png");
        req.setJumpType(BannerJumpType.COURSE_DETAIL);
        req.setJumpId(1001L);
        req.setSort(1);
        req.setIsEnabled(CommonEnum.YesOrNo.YES);
        return req;
    }

    /**
     * 构造已存在的轮播图实体
     *
     * @return 轮播图实体
     */
    private BannerDTO existing() {
        BannerDTO banner = new BannerDTO();
        banner.setId(9L);
        banner.setBizType(BannerBizType.LECTURER_COURSE);
        banner.setImageUrl("https://cdn.example.com/old.png");
        banner.setJumpType(BannerJumpType.LECTURER_DETAIL);
        banner.setJumpId(88L);
        banner.setSort(1);
        banner.setIsEnabled(CommonEnum.YesOrNo.YES);
        return banner;
    }
}
