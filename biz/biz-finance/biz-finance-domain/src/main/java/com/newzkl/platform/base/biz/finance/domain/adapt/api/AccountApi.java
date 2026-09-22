package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.ChannelRegisterReq;
import com.newzkl.platform.base.biz.finance.model.support.api.UpIdRes;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.PermissionRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * 账户域跨服务出站端口 (outbound port)
 *
 * <p>迁移: 原直连 {@code com.zkl.scm.user.rpc.facade.IAccountFacade};
 * 中台化后跨域只经端口, 由入口 starter 侧远程 consumer 覆盖默认实现。</p>
 *
 * @author KC
 */
public interface AccountApi {

    /**
     * 查询账户基础信息 (仅头像 + 昵称)
     *
     * @param client    端类型
     * @param accountId 账户ID
     * @return 账户基础信息, 无则 null
     */
    AccountGroupVO account(AccountEnum.Client client, Long accountId);

    /**
     * 获取账户多级上级链路
     *
     * @param client    端类型
     * @param accountId 账户ID
     * @return 上级链路结果
     */
    UpIdRes upId(AccountEnum.Client client, Long accountId);

    /**
     * 查询供应商提现限额
     *
     * @param accountId 供应商账户 id
     * @return 限额 (分), 无限制返回 0
     */
    Integer limitAmount(Long accountId);

    /**
     * 创建渠道商
     */
    void registerChannel(ChannelRegisterReq req);

    /**
     * 权益配置值对象
     *
     * @param level 甄选师等级
     * @return
     */
    PermissionRpcVO levelPermissionVO(AccountEnum.Identity identity, Integer level);

    /**
     * 按账号查微信 openId, 供汇付小程序支付回填
     *
     * @param accountId 账号ID
     * @return openId, 无则 null
     */
    String queryWxOpenId(Long accountId);
}
