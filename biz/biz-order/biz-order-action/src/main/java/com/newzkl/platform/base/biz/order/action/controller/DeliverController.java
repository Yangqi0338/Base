package com.newzkl.platform.base.biz.order.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.biz.order.action.cmd.DeliverCmd;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.model.req.DeliverCodeCommand;
import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.vo.DeliverVO;
import com.newzkl.platform.base.biz.order.model.vo.FullDeliverExcelVO;
import com.newzkl.platform.base.biz.order.model.vo.SplitDeliverExcelVO;
import com.newzkl.platform.base.common.core.logistics.LogisticsTrack;
import com.newzkl.platform.base.common.core.model.exception.EasyExcelErrorVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.office.EasyExcelUtil;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * 交易-发货
 * @author KC
 */
@RestController
@RequestMapping("/sale/deliver")
@FuncPermission("发货管理")
public class DeliverController {

    @Autowired
    private OrderDomain orderDomain;
    @Autowired
    private OrderService orderService;

    /**
     * 发货创建
     *
     * <p>{@code expressCompanyName} 值域为快递公司编码表 (见 {@code /sale/order/logisticsCompanies}),
     * 落库前归一到官方名称, 识别不出直接报错 —— 存了识别不出的公司名等于轨迹永远查不到</p>
     *
     * @param deliverCommand 发货入参
     * @return 空
     */
    @PostMapping("deliverCreate")
    @FuncPermission("发货创建")
    public PlatformResult<Void> deliverCreate(@Validated @RequestBody DeliverCommand deliverCommand) {
        orderService.deliverCreate(deliverCommand);
        return PlatformResult.success();
    }
    /**
     * 订单发货信息
     */
    @PostMapping("orderDeliverInfo")
    @ApiPending
    public PlatformResult<Map<Long, List<DeliverVO>>> orderDeliverInfo(@Validated @RequestBody DeliverCmd.OrderDeliverReq deliverInfoReq) {
        return PlatformResult.success(orderDomain.orderDeliverInfo(deliverInfoReq.getOrderNo()));
    }
    /**
     * 订单物流轨迹
     *
     * <p>拆单发货的订单一个包裹一条轨迹, 故返回列表。出参公司与单号字段同发货单口径
     * ({@code expressCompanyName} / {@code expressCompanyCode} / {@code expressNo}), 节点列表在 {@code nodes}</p>
     */
    @PostMapping("orderTrack")
    public PlatformResult<List<LogisticsTrack>> orderTrack(@Validated @RequestBody DeliverCmd.OrderDeliverReq orderTrackReq) {
        return PlatformResult.success(orderDomain.orderTrack(orderTrackReq.getOrderNo()));
    }
    /**
     * 修改物流单号
     *
     * <p>{@code expressCompanyName} 同 {@code deliverCreate}: 必须在快递公司编码表内, 落库前归一化。
     * {@code id} 传负数表示删除该发货单, 此时不校验公司名。仅待发货/待收货订单可改,
     * 已收货、已完成、已关闭一律拦截</p>
     */
    @PostMapping("deliverEdit")
    @FuncPermission("修改物流单号")
    public PlatformResult<Void> deliverEdit(@Validated @RequestBody DeliverCodeCommand deliverCodeCommand) {
        orderDomain.deliverEdit(deliverCodeCommand);
        return PlatformResult.success();
    }
    /**
     * 整单发货
     *
     * <p>Excel 「快递公司名称」列必须落在快递公司编码表内, 识别不出的行返回行号 (行 2 = 首个数据行), 不阻断其余行</p>
     * */
    @PostMapping(value = "/fullDeliver")
    @FuncPermission("整单发货")
    public PlatformResult<EasyExcelErrorVO> fullDeliver(MultipartFile file){
        try {
            //获取文件的输入流
            InputStream inputStream = file.getInputStream();
            //发货
            EasyExcelErrorVO easyExcelErrorVO = EasyExcelUtil.importBiz(inputStream, FullDeliverExcelVO.class, orderService::fullDeliver);
            return PlatformResult.success(easyExcelErrorVO);
        }catch (IOException exception){
            throw new  RuntimeException(exception);
        }
    }
    /**
     * 拆单发货
     *
     * <p>Excel 「快递公司名称」列必须落在快递公司编码表内, 识别不出的行返回行号 (行 2 = 首个数据行), 不阻断其余行</p>
     * */
    @PostMapping(value = "/splitDeliver")
    @FuncPermission("拆单发货")
    public PlatformResult<EasyExcelErrorVO> splitDeliver(MultipartFile file){
        try {
            //获取文件的输入流
            InputStream inputStream = file.getInputStream();
            //发货
            EasyExcelErrorVO easyExcelErrorVO = EasyExcelUtil.importBiz(inputStream, SplitDeliverExcelVO.class, orderService::splitDeliver);
            return PlatformResult.success(easyExcelErrorVO);
        }catch (IOException exception){
            throw new  RuntimeException(exception);
        }
    }
}
