package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.OrderPayRepository;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.PaymentDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.PaymentDO;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentQuery;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.OrderPayeeInfoVO;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author niu
 * @description:
 * @date 2023/12/19 17:19
 */
@Repository
@RequiredArgsConstructor
public class OrderPayRepositoryImpl extends RepositorySupport implements OrderPayRepository {

    private final PaymentDAO paymentDAO;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String saveOrderPayRecord(PaymentVO paymentVO, List<OrderPayeeInfoVO> payeeInfos) {
        PaymentDO payment = TransferUtils.transfer(paymentVO, PaymentDO::new);
        payment.setPayState(PaymentEnum.PayState.PENDING);
        payment.setTradeNo(BusinessCodeUtil.generate(BusinessType.PAYMENT));
        payment.setPayeeInfo(payeeInfos);
        paymentDAO.insert(payment);
        return payment.getTradeNo();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean alterPayState(String tradeNo, String tripartiteTradeNo) {
        if (tradeNo == null) {
            return false;
        }
        PaymentQuery query = new PaymentQuery();
        query.setTradeNo(tradeNo);
        query.setPayState(PaymentEnum.PayState.PENDING);
        return paymentDAO.update(null, paymentDAO.getLw(query)
                .toUpdate()
                .set(PaymentDO::getPayState, PaymentEnum.PayState.SUCCESS)
                .set(PaymentDO::getTripartiteTradeNo, tripartiteTradeNo)
                .set(PaymentDO::getPayTime, LocalDateTime.now())) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetTripartiteTradeNo(String tradeNo, String tripartiteTradeNo) {
        if (tradeNo == null) {
            return;
        }
        PaymentQuery query = new PaymentQuery();
        query.setTradeNo(tradeNo);
        paymentDAO.update(null, paymentDAO.getLw(query)
                .toUpdate()
                .set(PaymentDO::getTripartiteTradeNo, tripartiteTradeNo));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPayInfo(String tradeNo, String payInfo) {
        if (tradeNo == null || payInfo == null) {
            return;
        }
        PaymentQuery query = new PaymentQuery();
        query.setTradeNo(tradeNo);
        // 只写凭证列: 不碰状态与 update_time, 避免把超时关单的计时基准续命
        paymentDAO.update(null, paymentDAO.getLw(query)
                .toUpdate()
                .set(PaymentDO::getPayInfo, payInfo));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPayPending(String tradeNo) {
        if (tradeNo == null) {
            return;
        }
        PaymentQuery query = new PaymentQuery();
        query.setTradeNo(tradeNo);
        paymentDAO.update(null, paymentDAO.getLw(query)
                .toUpdate()
                .set(PaymentDO::getPayState, PaymentEnum.PayState.PENDING)
                .set(PaymentDO::getUpdateTime, LocalDateTime.now()));
    }

    @Override
    public TradeOrderInfoRes tradeOrderQuery(String tradeNo) {
        PaymentQuery query = new PaymentQuery();
        query.setTradeNo(tradeNo);
        PaymentDO payment = getOne(paymentDAO, paymentDAO.getLw(query));
        return TransferUtils.transfer(payment, TradeOrderInfoRes.class);
    }

    @Override
    public TradeOrderInfoRes tradeOrderQueryByOrderNo(String orderNo) {
        if (orderNo == null) {
            return null;
        }
        PaymentQuery query = new PaymentQuery();
        query.setExactOrderNo(orderNo);
        query.setOrderByIdDesc(true);
        // 同一订单可多次拉起支付, 这里取最新一条; selectOne 会在多行时直接抛 TooManyResults
        java.util.List<PaymentDO> paymentList = paymentDAO.selectList(paymentDAO.getLw(query));
        PaymentDO payment = paymentList == null || paymentList.isEmpty() ? null : paymentList.get(0);
        if (payment == null) {
            return null;
        }
        return TransferUtils.transfer(payment, TradeOrderInfoRes.class);
    }

    @Override
    public Page<PaymentVO> tradeOrderQuery(PaymentQuery query) {
        query.setOrderByIdDesc(true);
        Page<PaymentDO> pageList = paymentDAO.selectPage(RepositorySupport.page(query), paymentDAO.getLw(query));
        return TransferUtils.transferPage(pageList, PaymentVO.class);
    }

    @Override
    public List<PaymentVO> listTimeoutPending(LocalDateTime cancelTimeBefore, int limit) {
        PaymentQuery query = new PaymentQuery();
        query.setPayState(PaymentEnum.PayState.PENDING);
        // 用 le 而非 lt: 语义为「已到或已过取消时刻」; 缺 cancel_time 的历史单不命中, 依赖迁移回填
        Page<PaymentDO> page = paymentDAO.selectPage(new Page<>(1, Math.max(limit, 1)),
                paymentDAO.getLw(query)
                        .le(PaymentDO::getCancelTime, cancelTimeBefore)
                        .orderByAsc(PaymentDO::getCancelTime));
        return TransferUtils.transfers(page.getRecords(), PaymentVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean closePending(String tradeNo) {
        if (tradeNo == null) {
            return false;
        }
        PaymentQuery query = new PaymentQuery();
        query.setTradeNo(tradeNo);
        query.setPayState(PaymentEnum.PayState.PENDING);
        return paymentDAO.update(null, paymentDAO.getLw(query)
                .toUpdate()
                .set(PaymentDO::getPayState, PaymentEnum.PayState.CLOSED)
                .set(PaymentDO::getUpdateTime, LocalDateTime.now())) > 0;
    }
}
