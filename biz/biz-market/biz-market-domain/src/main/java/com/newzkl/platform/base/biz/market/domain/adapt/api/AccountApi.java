package com.newzkl.platform.base.biz.market.domain.adapt.api;

import java.util.List;

/**
 * 账号域跨服务出站端口 (outbound port)
 *
 * <p>分佣追代按报单人账号反查邀请树祖先链</p>
 *
 * @author noah
 */
public interface AccountApi {

    /**
     * 按账号ID查祖先链 (pid_list 字符串口径)
     *
     * @param accountId 账号ID (C 端会员)
     * @return pidList 祖先链串 (格式 '0,根id,父id,' 尾带逗号, 不含自身, 最后一段=直接上级);
     * 账号不存在或无链返回 null
     *
     * @ext 已被 {@link #ancestorChain(Long, int)} (邀请树实时链) 取代, 按 S3 原样保留仅摘除主链调用, 不删
     */
    @Deprecated
    String pidListByAccountId(Long accountId);

    /**
     * 按账号ID查邀请树祖先链
     *
     * @param accountId 账号ID (C 端会员)
     * @param maxDepth  最大追溯深度(含)
     * @return 祖先账号id序列, 深度升序, 第 0 项=直接邀请人(一代); 无树/无链返回空集非 null
     */
    List<Long> ancestorChain(Long accountId, int maxDepth);
}
