package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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
        return paymentDAO.update(new LambdaUpdateWrapper<PaymentDO>()
                .set(PaymentDO::getPayState, PaymentEnum.PayState.SUCCESS)
                .set(PaymentDO::getTripartiteTradeNo, tripartiteTradeNo)
                .set(PaymentDO::getPayTime, LocalDateTime.now())
                .eq(PaymentDO::getTradeNo, tradeNo)
                .eq(PaymentDO::getPayState, PaymentEnum.PayState.PENDING)
        ) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetTripartiteTradeNo(String tradeNo, String tripartiteTradeNo) {
        paymentDAO.update(new LambdaUpdateWrapper<PaymentDO>()
                .set(PaymentDO::getTripartiteTradeNo, tripartiteTradeNo)
                .eq(PaymentDO::getTradeNo, tradeNo)
        );
    }

    @Override
    public TradeOrderInfoRes tradeOrderQuery(String tradeNo) {
        PaymentDO payment = getOne(paymentDAO, new BaseLambdaQueryWrapper<PaymentDO>()
                .notEmptyEq(PaymentDO::getTradeNo, tradeNo));
        return TransferUtils.transfer(payment, TradeOrderInfoRes::new);
    }

    @Override
    public TradeOrderInfoRes tradeOrderQueryByOrderNo(String orderNo) {
        PaymentDO payment = paymentDAO.selectOne(new LambdaQueryWrapper<PaymentDO>().eq(PaymentDO::getOrderNo, orderNo).orderByDesc(PaymentDO::getId));
        if (payment == null) {
            return null;
        }
        return TransferUtils.transfer(payment, TradeOrderInfoRes.class);
    }

    @Override
    public Page<PaymentVO> tradeOrderQuery(PaymentQuery query) {
        LambdaQueryWrapper<PaymentDO> queryWrapper = paymentDAO.getLw(query)
                .orderByDesc(PaymentDO::getId);
        Page<PaymentDO> pageList = paymentDAO.selectPage(RepositorySupport.page(query), queryWrapper);
        return TransferUtils.transferPage(pageList, PaymentVO.class);
    }
}
