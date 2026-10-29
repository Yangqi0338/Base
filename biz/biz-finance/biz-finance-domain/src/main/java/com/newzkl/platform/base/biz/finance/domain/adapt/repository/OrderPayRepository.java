package com.newzkl.platform.base.biz.finance.domain.adapt.repository;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentQuery;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.OrderPayeeInfoVO;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author niu
 * @description:
 * @date 2023/12/19 17:01
 */
public interface OrderPayRepository {

    /**
     * 保存订单支付记录
     * @param req
     * @param payeeInfos
     * @return
     */
    String saveOrderPayRecord(PaymentVO req, List<OrderPayeeInfoVO> payeeInfos);

    /**
     * 更新支付状态
     * @param tradeNo
     * @param tripartiteTradeNo
     * @return
     */
    boolean alterPayState(String tradeNo,String tripartiteTradeNo);

    /**
     * 回填三方交易号
     *
     * <p>三方支付受理成功后才拿到三方单号, 需回写到已落库的支付单上。</p>
     *
     * @param tradeNo           支付单号
     * @param tripartiteTradeNo 三方交易号
     */
    void resetTripartiteTradeNo(String tradeNo, String tripartiteTradeNo);

    /**
     * 回填支付凭证
     *
     * <p>首次拉起三方受理成功时写入, 供同一支付单重发时原样回放;
     * 仅覆盖 {@code pay_info} 列, 不动状态与更新时间 —— 更新时间是超时关单的
     * 历史计时依据, 写凭证不应续命。</p>
     *
     * @param tradeNo 支付单号
     * @param payInfo 凭证 JSON
     */
    void resetPayInfo(String tradeNo, String payInfo);

    /**
     * 将支付单重置为待支付
     *
     * @param tradeNo 支付单号
     */
    void resetPayPending(String tradeNo);

    /**
     * 交易单信息查询
     * @param tradeNo
     * @return
     */
    TradeOrderInfoRes tradeOrderQuery(String tradeNo);

    /**
     * 按订单号查询交易单信息
     * @param orderNo 订单号
     * @return 交易单信息
     */
    TradeOrderInfoRes tradeOrderQueryByOrderNo(String orderNo);

    /**
     * 交易单信息分页查询
     *
     * @param query 充值记录查询
     * @return 支付记录分页
     */
    Page<PaymentVO> tradeOrderQuery(PaymentQuery query);

    /**
     * 查询已到取消时刻的待支付支付单
     *
     * <p>取消时刻取自支付单落库时预写的 {@code cancel_time}, 不由调用方传入时长;
     * 历史单缺该值时不再命中, 依赖迁移回填。</p>
     *
     * @param cancelTimeBefore 取消时间上限 (当前时刻)
     * @param limit            单轮最大条数
     * @return 待支付支付单
     */
    List<PaymentVO> listTimeoutPending(LocalDateTime cancelTimeBefore, int limit);

    /**
     * 将待支付支付单关闭 (仅 PENDING -> CLOSED)
     *
     * @param tradeNo 支付单号
     * @return 命中并关闭返回 true
     */
    boolean closePending(String tradeNo);
}
