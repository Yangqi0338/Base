package com.newzkl.platform.base.biz.store.domain.adapt.api;
import com.newzkl.platform.base.common.ddd.facade.ChannelStoreVO;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;

import java.util.List;
import java.util.Map;

/**
 * 账户域跨服务出站端口
 *
 * @author KC
 */
public interface AccountApi {

    /**
     * 按昵称模糊查询会员ID列表
     *
     * @param nickname 昵称
     * @return 会员ID列表, 无则空集合
     */
    List<Long> queryMember(String nickname);

    /**
     * 按会员ID列表批量查询会员分组信息
     *
     * @param accountIdList 会员ID列表
     * @return 会员分组信息列表, 无则空集合
     */
    List<AccountGroupInfo> queryMemberByAccountIdList(List<Long> accountIdList);

    /**
     * 按渠道商ID列表批量查询会员分组信息
     *
     * @param accountIdList 会员ID列表
     * @return 会员分组信息列表, 无则空集合
     */
    Map<Long, AccountInfo> queryChannel(List<Long> accountIdList);

    /**
     * 按供应商账号ID列表批量查询供应商展示信息
     *
     * @param accountIdList 供应商账号ID列表
     * @return 供应商账号ID -> 展示信息, 无则空 Map
     */
    Map<Long, AccountInfo> querySupplierByIds(List<Long> accountIdList);

    /**
     * 按手机号精确查询账号ID
     *
     * @param phone 手机号
     * @return 账号ID列表，无匹配返回空集合
     */
    List<Long> queryAccountIdsByPhone(String phone);

    /**
     * 按账号ID批量查询账号资料
     *
     * @param accountIdList 账号ID列表
     * @return 账号ID -> 账号资料（含手机号与最近登录时间），无匹配返回空Map
     */
    Map<Long, AccountInfo> queryAccountsByIds(List<Long> accountIdList);
}
