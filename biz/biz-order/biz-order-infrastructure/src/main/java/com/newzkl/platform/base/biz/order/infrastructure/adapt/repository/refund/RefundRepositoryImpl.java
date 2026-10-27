package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.refund;

import com.newzkl.platform.base.common.ddd.model.constant.RefundErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.statemachine.RefundStateMachine;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundFreightAddressVO;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundStateVO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.SkuOrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.refund.RefundDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.RefundDO;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.res.OrderRefundRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
* 售后单
* @author fang
*/
@Slf4j
@Repository
@RequiredArgsConstructor
public class RefundRepositoryImpl extends RepositorySupport implements RefundRepository {

    private final RefundDAO refundDAO;
    private final SkuOrderDAO skuOrderDAO;
    private final LocalMessageApi localMessageApi;

    @Override
    public Long refundSave(RefundDTO refund) {
        // 初始态(待渠道商/供应商审核)也要能被超时 job 按 state_time 捞到
        if (refund.getStateTime() == null) {
            refund.setStateTime(LocalDateTime.now());
        }
        // 预分配主键: 调用方(建单自动审核/出参)依赖返回的售后单 ID, 只回填 DO 会让 DTO 恒为 null
        if (refund.getId() == null) {
            refund.setId(SnowflakeGenerator.getSnowflakeId());
        }
        refundDAO.insert(TransferUtils.transfer(refund, RefundDO.class));
        return refund.getId();
    }

    @Override
    public int refundUpdate(RefundDTO refund) {
        if (refund == null || refund.getId() == null) {
            return 0;
        }
        RefundDO target = TransferUtils.transfer(refund, RefundDO.class);
        RefundDO current = refundDAO.selectById(refund.getId());
        if (current == null) {
            return 0;
        }
        RefundEnum.State from = current.getRefundState();
        RefundEnum.State to = target.getRefundState();
        // 未改状态: 普通整行更新, 不过状态机
        if (to == null || to == from) {
            return refundDAO.updateById(target);
        }
        // 改状态: 状态机守卫 + CAS 限定旧态, 防并发重复流转; 刷新状态变化时间供超时 job 计时
        RefundStateMachine.assertTransit(from, to);
        target.setStateTime(LocalDateTime.now());
        RefundQuery query = new RefundQuery();
        query.setId(refund.getId());
        query.setRefundState(from);
        int effectRow = refundDAO.update(target, refundDAO.getLw(query));
        if (effectRow <= 0) {
            log.warn("售后状态更新失败(旧状态已被并发变更), refundId={}, 旧状态={}",
                    refund.getId(), RefundStateMachine.desc(from));
            ThrowsException.exception(RefundErrorCode.STATE_CONFLICT);
        }
        return effectRow;
    }

    @Override
    public RefundDTO refund(Long refundId) {
        RefundDO refund = refundDAO.selectById(refundId);
        return TransferUtils.transfer(refund, RefundDTO.class);
    }

    @Override
    public RefundDTO refundByOrderNo(String orderNo) {
        if (StrUtil.isBlank(orderNo)) {
            return null;
        }
        RefundQuery query = RefundQuery.builder()
                .orderNo(orderNo)
                .build();
        BaseLambdaQueryWrapper<RefundDO> queryWrapper = refundDAO.getLw(query);
        queryWrapper.orderByDesc(RefundDO::getId);
        RefundDO refund = getOne(refundDAO, queryWrapper);
        return TransferUtils.transfer(refund, RefundDTO.class);
    }

    @Override
    public Page<RefundDTO> refundPage(RefundQuery refundQuery) {
        Page<RefundDO> refundPage = refundDAO.selectPage(RepositorySupport.page(refundQuery), refundDAO.getLw(refundQuery));
        return TransferUtils.transferPage(refundPage, RefundDTO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateState(RefundDTO refundEdit, Long refundId, RefundEnum.State sourceState, RefundEnum.State toState) {
        // 状态机守卫: 非法流转直接拒绝, 避免脏状态落库
        RefundStateMachine.assertTransit(sourceState, toState);
        RefundQuery query = new RefundQuery();
        query.setId(refundId);
        query.setRefundState(sourceState);
        // 每次流转都刷新 state_time (调用方显式传值优先), 否则售后超时 job 永远捞不到单
        LocalDateTime stateTime = refundEdit.getStateTime() == null ? LocalDateTime.now() : refundEdit.getStateTime();
        return refundDAO.update(refundDAO.getLw(query).toUpdate()
                .append(RefundDO::getRefundStateLog, toState)
                .notEmptySet(RefundDO::getStateTime, stateTime)
                .notEmptySet(RefundDO::getOutRefundId, refundEdit.getOutRefundId())
                .notEmptySet(RefundDO::getStoreAutoTime, refundEdit.getStoreAutoTime())
                .notEmptySet(RefundDO::getRefundExt, refundEdit.getRefundExt())
                .set(RefundDO::getRefundState, toState)
        );
    }

    @Override
    public int updateState(Long refundId, RefundEnum.State sourceState, RefundEnum.State toState) {
        // 状态机守卫: 非法流转直接拒绝
        RefundStateMachine.assertTransit(sourceState, toState);
        RefundQuery query = new RefundQuery();
        query.setId(refundId);
        query.setRefundState(sourceState);
        // from_order_state 是建单时的订单状态 (OrderEnum), 不能写入售后状态, 否则供应商列表按 SENDING 过滤会误伤
        return refundDAO.update(refundDAO.getLw(query).toUpdate()
                .append(RefundDO::getRefundStateLog, toState)
                .set(RefundDO::getStateTime, LocalDateTime.now())
                .set(RefundDO::getRefundState, toState)
        );
    }

    @Override
    public List<ApiRefundStateVO> accountRefundState(Long accountId, List<Long> refundIdList) {
        RefundQuery query = new RefundQuery();
        query.setChannelId(accountId);
        query.setIdList(refundIdList);
        return list(refundDAO,refundDAO.getLw(query), ApiRefundStateVO.class);
    }

    @Override
    public List<OrderRefundRes> orderRefundResList(String orderNo, List<Long> spuIds) {
        SkuOrderQuery query = new SkuOrderQuery();
        query.setOrderNo(orderNo);
        query.setSpuIdList(spuIds);
        return skuOrderDAO.orderRefundResList(skuOrderDAO.getLw(query).unwrap("t"));
    }

    @Override
    public Page<RefundDTO> page(RefundQuery refundQuery) {
        Page<RefundDO> refundList = refundDAO.selectPage(RepositorySupport.page(refundQuery), refundDAO.getLw(refundQuery));
        return TransferUtils.transferPage(refundList, RefundDTO.class);
    }

    @Override
    public ApiRefundFreightAddressVO getOutRefundAddress(Long orderId, Long spuId) {
        RefundQuery query = new RefundQuery();
        query.setOrderId(orderId);
        query.setSpuId(spuId);
        String outRefundAddress = findOneField(refundDAO, refundDAO.getLw(query), RefundDO::getOutRefundAddress);
        return JSONUtil.toBean(outRefundAddress, ApiRefundFreightAddressVO.class);
    }

    @Override
    public Integer countTotalRefunding(OrderQuery orderQuery) {
        RefundQuery query = RefundQuery.builder()
                .memberId(CollUtil.getFirst(orderQuery.getMemberIdList()))
                .storeId(orderQuery.getStoreId())
                .refundStateList(CollUtil.newArrayList(
                        RefundEnum.State.CHANNEL_WAIT, RefundEnum.State.SUPPLIER_WAIT,
                        RefundEnum.State.FREIGHT_WAIT, RefundEnum.State.RECEIVE_WAIT,
                        RefundEnum.State.PLATFORM_WAIT, RefundEnum.State.MONEY_ING
                )).build();
        return refundDAO.selectCount(refundDAO.getLw(query)).intValue();
    }

    @Override
    public Integer countRefund(RefundQuery refundQuery) {
        return refundDAO.selectCount(refundDAO.getLw(refundQuery)).intValue();
    }
}
