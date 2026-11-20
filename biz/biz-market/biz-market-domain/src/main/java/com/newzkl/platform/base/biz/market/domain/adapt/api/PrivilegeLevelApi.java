package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.newzkl.platform.base.biz.market.model.dto.market.PrivilegeLevelDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;

import java.util.List;

/**
 * 权益等级出站端口
 *
 * <p>套餐目录校验等级与展示等级信息, 经账户域只读契约获取, 不直连账户域</p>
 *
 * @author KC
 */
public interface PrivilegeLevelApi {

    /**
     * 按主键查询权益等级
     *
     * @param levelId 等级ID
     * @return 等级信息, 不存在返回 null
     */
    PrivilegeLevelDTO level(Long levelId);

    /**
     * 按端与权益场景查询等级列表
     *
     * @param client   端
     * @param planType 权益场景
     * @return 等级列表, 无数据返回空集合
     */
    List<PrivilegeLevelDTO> listLevels(AccountEnum.Client client, PrivilegeEnum.PlanType planType);
}
