package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreZoneRepository;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreZoneDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreZoneDO;
import com.newzkl.platform.base.biz.store.model.dto.StoreZone;
import com.newzkl.platform.base.biz.store.model.query.StoreZoneQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreZoneRes;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreZoneEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 门店专区仓储实现
 *
 * <p>单表两型：专区行（{@link StoreZoneEnum.Type#LOCAL}）与商品快照行
 * （{@link StoreZoneEnum.Type#GOODS}，{@code pid} 关联专区头）。</p>
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class StoreZoneRepositoryImpl extends RepositorySupport implements StoreZoneRepository {

    private final StoreZoneDAO storeZoneDAO;

    @Override
    public Page<StoreZoneRes> storeZonePage(StoreZoneQuery req) {
        req.setDataType(StoreZoneEnum.Type.LOCAL);
        Page<StoreZoneDO> page = storeZoneDAO.selectPage(RepositorySupport.page(req), storeZoneDAO.getLw(req));

        // createName 非 DO 同名列（BaseDO 改 creator_id + executor JSON），需从 executor 回填
        List<StoreZoneRes> records = page.getRecords().stream()
                .map(entity -> {
                    StoreZoneRes res = TransferUtils.transfer(entity, StoreZoneRes.class);
                    res.setCreateId(entity.getCreatorId());
                    if (entity.getExecutor() != null) {
                        res.setCreateName(entity.getExecutor().getCreatorName());
                    }
                    return res;
                })
                .collect(Collectors.toList());
        Page<StoreZoneRes> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return result;
    }

    @Override
    public void create(StoreZone storeZone) {
        StoreZoneDO entity = TransferUtils.transfer(storeZone, StoreZoneDO::new);
        storeZoneDAO.insert(entity);
        storeZone.setId(entity.getId());
    }

    @Override
    public void update(StoreZone storeZone) {
        storeZoneDAO.updateById(TransferUtils.transfer(storeZone, StoreZoneDO::new));
    }

    @Override
    public void batchCreateGoods(List<StoreZone> goodsList) {
        if (CollUtil.isEmpty(goodsList)) {
            return;
        }
        storeZoneDAO.insert(TransferUtils.transfers(goodsList, StoreZoneDO::new));
    }

    @Override
    public void deleteGoodsByPid(Long pid) {
        if (pid == null) {
            return;
        }
        StoreZoneQuery query = new StoreZoneQuery();
        query.setPid(pid);
        query.setDataType(StoreZoneEnum.Type.GOODS);
        storeZoneDAO.delete(storeZoneDAO.getLw(query));
    }

    @Override
    public void increaseGoodsNum(String storeZoneCode, Integer increaseNum) {
        storeZoneDAO.update(null, storeZoneDAO.getLw(localZoneQuery(storeZoneCode)).toUpdate()
                .setSql("goods_num = goods_num + " + increaseNum));
    }

    @Override
    public void increaseOrderNum(String storeZoneCode, Integer increaseNum) {
        storeZoneDAO.update(null, storeZoneDAO.getLw(localZoneQuery(storeZoneCode)).toUpdate()
                .setSql("order_num = order_num + " + increaseNum));
    }

    /**
     * 构建专区头行查询条件
     *
     * @param storeZoneCode 专区code
     * @return 查询条件
     */
    private StoreZoneQuery localZoneQuery(String storeZoneCode) {
        StoreZoneQuery query = new StoreZoneQuery();
        query.setZoneCode(storeZoneCode);
        query.setDataType(StoreZoneEnum.Type.LOCAL);
        return query;
    }
}
