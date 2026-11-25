package com.newzkl.platform.base.biz.market.domain.adapt.api;

/**
 * 账号域跨服务出站端口 (outbound port)
 *
 * <p>分佣追代按报单人账号反查邀请树祖先链</p>
 *
 * @author noah
 */
public interface AccountApi {

    /**
     * 按账号ID查祖先链
     *
     * @param accountId 账号ID (C 端会员)
     * @return pidList 祖先链串 (格式 '0,根id,父id,' 尾带逗号, 不含自身, 最后一段=直接上级);
     * 账号不存在或无链返回 null
     */
    String pidListByAccountId(Long accountId);
}
