package com.newzkl.platform.base.biz.content.domain.adapt.api;

import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;

import java.util.List;

/**
 * 商品域 SPU 查询端口
 *
 * <p>素材绑定商品短视频与业务列表回填所需; 只读, 不改变商品域状态</p>
 *
 * @author KC
 */
public interface SpuInfoApi {

    /**
     * 按主键批量查询 SPU 简要信息
     *
     * @param spuIdList SPU 主键列表
     * @return SPU 列表, 无匹配返回空列表
     */
    List<SpuSimpleDTO> listByIds(Long accountId, List<Long> spuIdList);
}
