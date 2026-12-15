package com.newzkl.platform.base.common.ddd.model.vo;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * 链上存证展示信息, 切面动态构造后以 chain 键注入到标注字段同级
 *
 * @param clientId      存证链客户端标识
 * @param chainTxHash   链上交易 hash
 * @param evidenceNo    存证编号
 * @param evidenceState 上链状态
 * @param bizTypeDesc   存证类型描述 (业务类型文案, 如 商品审核通过)
 * @author noah
 */
@RecordBuilder
public record ChainVO(String clientId, String chainTxHash, String evidenceNo, BlockchainEnum.State evidenceState,
                      String bizTypeDesc) {
}
