package com.newzkl.platform.base.biz.order.infrastructure.dao.settle;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SettleRecordDO;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* 结算记录表
* @author fang
*/
@Mapper
public interface SettleRecordDAO extends BaseMapper<SettleRecordDO> {

    List<SettleOrderWaitVO> settleTypeList(@Param("query") SettleTypeListReq settleTypeList);

    /**
     * 构建结算记录查询条件
     *
     * <p>保持历史"无条件"语义: 结算记录分页不按任何字段过滤, 分页参数由调用方
     * 分页对象携带; 入参仅为统一 DAO 主方法签名取 {@link SettleRecordQuery},
     * 当前不追加条件。后续业务确认过滤口径 (如 {@code supplierId}) 时在此增补分支。</p>
     *
     * @param query 查询条件
     * @return 查询包装器, 恒非 null
     */
    default BaseLambdaQueryWrapper<SettleRecordDO> getLw(SettleRecordQuery query) {
        return new BaseLambdaQueryWrapper<SettleRecordDO>();
    }
}
