package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreAccount;
import com.newzkl.platform.base.biz.store.model.query.StoreAccountQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;

import java.util.List;
import java.util.Map;

/**
 * 门店用户关系
 */
public interface StoreAccountRepository {

    /**
     * 分页查询门店客户关系
     *
     * @param query 查询条件
     * @return 门店客户分页
     */
    Page<StoreAccountRes> queryStoreAccountPage(StoreAccountQuery query);

    /**
     * 查询单条门店客户关系
     *
     * @param query 查询条件
     * @return 门店客户关系, 无则 null
     */
    StoreAccount storeAccount(StoreAccountQuery query);

    /**
     * 门店客户关系是否存在
     *
     * @param query 查询条件
     * @return 是否存在
     */
    boolean exists(StoreAccountQuery query);

    /**
     * 新增门店客户关系
     *
     * @param storeAccount 门店客户关系
     */
    void createStoreAccount(StoreAccount storeAccount);

    /**
     * 修改门店客户关系
     *
     * @param storeAccount 门店客户关系
     */
    void updateStoreAccount(StoreAccount storeAccount);

    /**
     * 刷新用户关联门店缓存
     *
     * @param accountId 客户ID
     */
    void refreshStoreAccountCache(Long accountId);

    /**
     * 获取用户的默认门店
     *
     * @param accountId 客户ID
     * @return 默认门店ID, 无则 null
     */
    Long getDefaultStoreId(Long accountId);

    /**
     * 查询门店客户总数
     * key 门店ID value 门店客户总数
     *
     * @param storeIdList 门店ID列表
     * @return 门店客户总数
     */
    Map<Long, Integer> storeAccountCount(List<Long> storeIdList);

    /**
     * 批量统计门店有效会员账号去重数
     *
     * <p>排除已拉黑关系, 同一会员在同一门店多条关系只计一次</p>
     *
     * @param storeIdList 门店ID列表
     * @return 门店ID -> 有效会员账号数; 无关系门店不落键
     */
    Map<Long, Integer> storeMemberCount(List<Long> storeIdList);
}
