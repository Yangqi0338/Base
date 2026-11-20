package com.newzkl.platform.base.biz.account.domain.service;

import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.req.LevelReq;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;

import java.util.List;

/**
 * 等级领域服务
 *
 * @author KC
 */
public interface LevelDomain {

    /**
     * 保存等级模板
     *
     * <p>id 为空新增, 非空修改; 同一端、同一权益场景下级别不可重复,
     * 修改时端、权益场景与级别不可变更</p>
     *
     * @param req 等级入参
     * @return 主键 ID
     */
    Long save(LevelReq req);

    /**
     * 等级模板列表
     *
     * @param query 查询条件
     * @return 等级出参列表, 无数据返回空集合
     */
    List<LevelRes> list(LevelQuery query);
}
