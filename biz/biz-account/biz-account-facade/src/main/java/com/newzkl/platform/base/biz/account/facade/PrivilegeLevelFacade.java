package com.newzkl.platform.base.biz.account.facade;

import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcVO;

import java.util.List;

/**
 * 权益等级只读契约 (inbound provider)
 *
 * <p>供套餐目录等跨域场景校验等级与展示等级信息, 避免调用方直连账户域等级模型</p>
 *
 * @author KC
 */
public interface PrivilegeLevelFacade {

    /**
     * 按主键查询权益等级
     *
     * @param query 等级主键查询
     * @return 等级视图, 不存在返回 null
     */
    PrivilegeLevelRpcVO getLevel(PrivilegeLevelRpcQuery query);

    /**
     * 按端与权益场景查询等级列表
     *
     * @param query 端与场景查询
     * @return 等级列表, 无数据返回空集合
     */
    List<PrivilegeLevelRpcVO> listLevels(PrivilegeLevelListRpcQuery query);
}
