package com.newzkl.platform.base.biz.store.domain.store.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountPayMsg;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountCreateReq;
import com.newzkl.platform.base.biz.store.model.query.StoreAccountQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreAccountUpdateReq;
import com.newzkl.platform.base.biz.store.model.res.StoreAccountRes;

import java.util.List;
import java.util.Map;

/**
 * 门店用户关系
 */
public interface StoreAccountDomain {

    void createStoreAccount(StoreAccountCreateReq req);

    /**
     * 注册时绑定来源门店，门店不存在或写入失败时抛出异常，供注册事务回滚。
     *
     * @param req 会员账号与来源门店
     */
    void bindOnRegistration(StoreAccountCreateReq req);

    void updateStoreAccount(StoreAccountUpdateReq req);

    Page<StoreAccountRes> queryStoreAccountPage(StoreAccountQuery req);

    void storeAccountPayEvent(StoreAccountPayMsg storeAccountPayMsg);

    /**
     * 获取用户的默认门店
     * @param accountId
     * @return
     */
    Long getDefaultStoreId(Long accountId);

    /**
     * 查询门店客户总数
     * key 门店ID value 门店客户总数
     * @param storeIdList
     * @return
     */
    Map<Long, Integer> storeAccountCount(List<Long> storeIdList);

    /**
     * 按会员账号批量查询默认关联门店
     *
     * <p>一个会员绑定一个门店，仅查询默认门店关系</p>
     *
     * @param accountIdList 会员账号ID列表
     * @return 会员账号ID -> 默认关联门店(含门店名称); 无关联不落键
     */
    Map<Long, StoreAccountRes> batchQueryStoreByAccountIds(List<Long> accountIdList);
}
