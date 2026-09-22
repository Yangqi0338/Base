package com.newzkl.platform.base.biz.account.model.assembler;

import com.newzkl.platform.base.biz.account.model.level.req.LevelReq;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.biz.account.model.level.vo.LevelVO;
import com.newzkl.platform.base.common.ddd.facade.LevelRpcVO;
import com.newzkl.platform.base.common.ddd.model.BaseAssembler;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import org.mapstruct.Mapper;

/**
 * 等级转换器
 *
 * @author KC
 */
@Mapper(componentModel = "spring", uses = {BaseConvert.class})
public interface LevelAssembler extends BaseAssembler<LevelReq, LevelVO> {

    /**
     * 领域视图转对外出参
     *
     * @param it 领域视图
     * @return 对外出参
     */
    LevelRes vo2Res(LevelVO it);

    /**
     * 等级出参转 RPC 视图
     *
     * @param res 等级出参
     * @return RPC 视图
     */
    LevelRpcVO res2RpcVO(LevelRes res);
}
