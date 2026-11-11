package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SkuDO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
* sku
* @author fang
*/
@Mapper
@Repository
public interface SkuDAO extends BaseMapper<SkuDO> {

    /**
     * 构建 SKU 通用条件包装器
     *
     * @param query SKU 查询, 可为 null
     * @return 条件包装器, 恒非 null
     */
    default BaseLambdaQueryWrapper<SkuDO> getLw(SkuQuery query) {
        BaseLambdaQueryWrapper<SkuDO> wrapper = new BaseLambdaQueryWrapper<SkuDO>()
                .notEmptyIn(SkuDO::getId, query.getIdList())
                .notEmptyIn(SkuDO::getSpuId, query.getSpuIdList())
                .notEmptyIn(SkuDO::getOutSkuId, query.getOutSkuIdList())
                .notEmptyEq(SkuDO::getItemCode, query.getItemCode());
        wrapper.orderBy(query);
        return wrapper;
    }
}