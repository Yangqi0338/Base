package com.newzkl.platform.base.biz.user.application.relation.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.user.application.relation.service.UserCollectionService;
import com.newzkl.platform.base.biz.user.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.user.domain.adapt.repository.UserCollectionRepository;
import com.newzkl.platform.base.biz.user.model.relation.req.UncollectedProductReq;
import com.newzkl.platform.base.biz.user.model.relation.req.UserCollectionCreateReq;
import com.newzkl.platform.base.biz.user.model.relation.query.UserCollectionQuery;
import com.newzkl.platform.base.biz.user.model.relation.req.UserCollectionReq;
import com.newzkl.platform.base.biz.user.model.relation.dto.UserCollectionDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户收藏应用服务实现
 *
 * <p>编排"查已删记录 → 复活 or 新建"(取消收藏为物理删, 实际只走新建)。跨域富化经
 * {@link StoreGoodsApi} 端口调 biz-store {@code StoreGoodsFacade}:
 * collect 回填铺货快照(storeId/spuId/skuId/price), list/page 富化实时
 * price/sellNum/spuName/mainImage/storeId。</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserCollectionServiceImpl implements UserCollectionService {

    private final UserCollectionRepository userCollectionRepository;

    private final StoreGoodsApi storeGoodsApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserCollectionDTO collectProduct(UserCollectionCreateReq req) {
        Long userId = req.getUserId();
        Long storeGoodsId = req.getStoreGoodsId();

        return userCollectionRepository.findWithDeletedByUserIdAndProductId(userId, storeGoodsId)
                .orElseGet(() -> {
                    // 对等旧逻辑: 经铺货端口校验并回填 storeId/spuId/skuId/price 快照
                    // (前端只带 storeDistributionId/spuName/mainImage)
                    StoreGoodsDetailRpcVO distribution = storeGoodsApi.selectById(storeGoodsId);
                    if (distribution == null || distribution.getId() == null) {
                        ThrowsException.exception(BaseErrorCode.PARAM.getCode(), "无效的铺货ID：" + storeGoodsId);
                    }
                    UserCollectionDTO newCollection = TransferUtils.transfer(req, UserCollectionDTO::new, (source, target) -> {
                        target.setStoreId(distribution.getStoreId());
                        target.setSpuId(distribution.getGoodsId());
                        target.setSkuId(distribution.getSkuId());
                        if (target.getPrice() == null) {
                            target.setPrice(distribution.getSellPrice());
                        }
                        target.setIsValid(CommonEnum.YesOrNo.YES);
                        target.setCollectionTime(LocalDateTime.now());
                    });
                    UserCollectionDTO saved = userCollectionRepository.save(newCollection);
                    log.info("用户[{}]新增收藏：铺货ID={}, SPU={}, SKU={}",
                            userId, storeGoodsId, distribution.getGoodsId(), distribution.getSkuId());
                    return saved;
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean uncollectProduct(UncollectedProductReq req) {
        List<Long> idList = new ArrayList<>();
        CollUtil.addAll(idList, req.getIdList());
        if (CollUtil.isEmpty(idList)) {
            UserCollectionQuery query = new UserCollectionQuery();
            query.setUserId(SecurityUtils.getAccountId());
            query.setStoreId(req.getStoreId());
            query.setSpuId(req.getGoodsId());
            query.resetQueryList();
            List<UserCollectionDTO> list = userCollectionRepository.findPageByUserId(query).getRecords();
            list.forEach(userCollection -> idList.add(userCollection.getId()));
        }
        idList.forEach(userCollectionRepository::logicDeleteByUserIdAndProductId);
        return true;
    }

    @Override
    public Boolean uncollectedInvalidProduct() {
        return userCollectionRepository.uncollectedInvalidProduct(SecurityUtils.getAccountId());
    }

    @Override
    public List<UserCollectionDTO> getUserCollections(Long userId) {
        return enrich(userCollectionRepository.findByUserId(userId));
    }

    @Override
    public boolean checkIsCollected(UserCollectionReq req) {
        return userCollectionRepository
                .findWithDeletedByUserIdAndProductId(req.getUserId(), req.getStoreGoodsId())
                .isPresent();
    }

    @Override
    public Page<UserCollectionDTO> getUserCollectionsPage(UserCollectionQuery query) {
        Page<UserCollectionDTO> page = userCollectionRepository.findPageByUserId(query);
        page.setRecords(enrich(page.getRecords()));
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void validUserCollection(List<Long> storeGoodsIds, Boolean valid) {
        if (CollUtil.isEmpty(storeGoodsIds) || valid == null) {
            return;
        }
        List<Long> ids = storeGoodsIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }
        // 上下架联动: 一次条件更新该批铺货的全部收藏记录有效性, 不区分收藏人
        Boolean updated = userCollectionRepository.validByDistributionIds(ids, CommonEnum.YesOrNo.getByBool(valid));
        log.info("铺货收藏有效性联动: 铺货ID={}, 目标有效={}, 是否命中记录={}", ids, valid, updated);
    }

    /**
     * 铺货实时数据富化
     *
     * <p>按铺货ID批量查 {@code StoreGoodsFacade},
     * 覆盖 price(实时销售价)/sellNum/spuName/mainImage/storeId; 铺货已删的保留收藏快照。</p>
     *
     * @param list 收藏列表
     * @return 富化后的收藏列表
     */
    private List<UserCollectionDTO> enrich(List<UserCollectionDTO> list) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        List<Long> storeGoodsIds = list.stream()
                .map(UserCollectionDTO::getStoreGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (storeGoodsIds.isEmpty()) {
            return list;
        }
        Map<Long, StoreGoodsDetailRpcVO> distributionMap = storeGoodsApi.listByIds(storeGoodsIds).stream()
                .filter(vo -> vo.getId() != null)
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getId, Function.identity(), (a, b) -> a));
        list.forEach(dto -> {
            StoreGoodsDetailRpcVO vo = distributionMap.get(dto.getStoreGoodsId());
            if (vo == null) {
                return;
            }
            if (vo.getSellPrice() != null) {
                dto.setPrice(vo.getSellPrice());
            }
            dto.setSellNum(vo.getSellNum());
            if (StringUtils.isNotBlank(vo.getSpuName())) {
                dto.setSpuName(vo.getSpuName());
            }
            String img = StringUtils.isNotBlank(vo.getSkuImg()) ? vo.getSkuImg() : vo.getSpuImg();
            if (StringUtils.isNotBlank(img)) {
                dto.setMainImage(img);
            }
            if (vo.getStoreId() != null) {
                dto.setStoreId(vo.getStoreId());
            }
        });
        return list;
    }
}
