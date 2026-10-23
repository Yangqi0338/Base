package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.BannerRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.BannerDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.BannerDO;
import com.newzkl.platform.base.biz.content.model.banner.entity.BannerDTO;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.query.BannerPageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 轮播图仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class BannerRepositoryImpl extends RepositorySupport implements BannerRepository {

    private final BannerDAO bannerDAO;

    @Override
    public Long save(BannerDTO banner) {
        BannerDO entity = TransferUtils.transfer(banner, BannerDO::new);
        bannerDAO.insert(entity);
        banner.setId(entity.getId());
        banner.setCreateTime(entity.getCreateTime());
        return entity.getId();
    }

    @Override
    public void update(BannerDTO banner) {
        bannerDAO.updateById(TransferUtils.transfer(banner, BannerDO::new));
    }

    @Override
    public void deleteById(Long id) {
        bannerDAO.deleteById(id);
    }

    @Override
    public BannerDTO getById(Long id) {
        return TransferUtils.transfer(bannerDAO.selectById(id), BannerDTO.class);
    }

    @Override
    public Page<BannerDTO> page(BannerPageQuery query) {
        Page<BannerDO> page = bannerDAO.selectPage(RepositorySupport.page(query), bannerDAO.getLw(query));
        return TransferUtils.transferPage(page, BannerDTO.class);
    }

    @Override
    public List<BannerDTO> listEnabled(BannerBizType bizType, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Page<BannerDO> page = bannerDAO.selectPage(new Page<>(1, limit, false),
                bannerDAO.getEnabledLw(bizType, null)
                        .orderByAsc(BannerDO::getSort)
                        .orderByAsc(BannerDO::getId));
        return TransferUtils.transfers(page.getRecords(), BannerDTO::new);
    }

    @Override
    public int countEnabled(BannerBizType bizType, Long excludeId) {
        Long count = bannerDAO.selectCount(bannerDAO.getEnabledLw(bizType, excludeId));
        return count == null ? 0 : count.intValue();
    }
}
