package com.newzkl.platform.base.biz.order.infrastructure.dao.refund;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.order.infrastructure.entity.RefundDO;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
* 售后单
* @author KC
*/
@Mapper
public interface RefundDAO extends BaseMapper<RefundDO> {

    default BaseLambdaQueryWrapper<RefundDO> getLw(RefundQuery query){
        BaseLambdaQueryWrapper<RefundDO> lw = new BaseLambdaQueryWrapper<RefundDO>()
                .notEmptyIn(RefundDO::getId, query.getIdList())
                .notEmptyEq(RefundDO::getOrderNo, query.getOrderNo())
                .notEmptyEq(RefundDO::getOrderId, query.getOrderId())
                .notEmptyEq(RefundDO::getMemberId, query.getMemberId())
                .notEmptyIn(RefundDO::getMemberId, query.getMemberIdList())
                .notEmptyEq(RefundDO::getOrderType, query.getOrderType())
                .notEmptyEq(RefundDO::getRefundType, query.getRefundType())
                .notEmptyIn(RefundDO::getRefundState, query.getRefundStateList())
                .notEmptyEq(RefundDO::getSupplierId, query.getSupplierId())
                .notEmptyEq(RefundDO::getChannelId, query.getChannelId())
                .notEmptyLt(RefundDO::getStateTime, query.getStateTimeLess())
                .notEmptyNotIn(RefundDO::getFromOrderState, query.getFromOrderStateNot())
                .between(RefundDO::getCreateTime, query.getCreateTime())
                .jsonEq(RefundDO::getItem, "spuId",query.getSpuId())
                // 排序由查询对象 sortField/sortMode 携带(空则不拼 order by)
                ;
        // item 是 JSON 数组, 商品名要按 $[*].spuName 取; 单值路径 $.spuName 取不到任何项
        String spuName = StrUtil.trim(query.getSpuName());
        lw.apply(StrUtil.isNotBlank(spuName),
                "JSON_EXTRACT(item, '$[*].spuName') LIKE {0}",
                "%" + spuName + "%");
        lw.orderBy(query);
        return lw;
    }
}