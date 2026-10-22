package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.goods.domain.adapt.repository.RecommendRepository;
import com.newzkl.platform.base.biz.goods.facade.model.recommend.RecommendGoodsDTO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.GoodsRecommendDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.GoodsRecommendDO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 商品推荐位仓储实现
 */
@Repository
@RequiredArgsConstructor
public class RecommendRepositoryImpl extends RepositorySupport implements RecommendRepository {

    private final GoodsRecommendDAO goodsRecommendDAO;

    @Override
    public void deleteByStoreAndType(Long storeId, RecommendEnum.Type type) {
        goodsRecommendDAO.delete(goodsRecommendDAO.getLw(storeId, type));
    }

    @Override
    public List<RecommendGoodsDTO> listByStoreAndType(Long storeId, RecommendEnum.Type type) {
        List<GoodsRecommendDO> list = goodsRecommendDAO.selectList(goodsRecommendDAO.getLw(storeId, type).orderByAsc(GoodsRecommendDO::getSort));
        return TransferUtils.transfers(list, RecommendGoodsDTO.class);
    }

    @Override
    public void deleteByType(RecommendEnum.Type type) {
        goodsRecommendDAO.delete(goodsRecommendDAO.getLw(type));
    }

    @Override
    public List<RecommendGoodsDTO> listByType(RecommendEnum.Type type) {
        List<GoodsRecommendDO> list = goodsRecommendDAO.selectList(goodsRecommendDAO.getLw(type).orderByAsc(GoodsRecommendDO::getSort));
        return TransferUtils.transfers(list, RecommendGoodsDTO.class);
    }

    @Override
    public void batchSave(List<RecommendGoodsDTO> recommendList) {
        for (RecommendGoodsDTO recommendGoodsDTO : recommendList) {
            GoodsRecommendDO goodsRecommendDO = TransferUtils.transfer(recommendGoodsDTO, GoodsRecommendDO.class);
            goodsRecommendDO.preInsert();
            goodsRecommendDAO.insert(goodsRecommendDO);
        }
    }
}
