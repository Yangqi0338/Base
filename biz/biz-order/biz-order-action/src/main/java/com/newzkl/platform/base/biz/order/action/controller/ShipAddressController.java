package com.newzkl.platform.base.biz.order.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.service.ShipAddressDomain;
import com.newzkl.platform.base.biz.order.model.req.query.ShipAddressQuery;
import com.newzkl.platform.base.biz.order.model.req.ShipAddressReq;
import com.newzkl.platform.base.biz.order.model.res.ShipAddressRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.model.req.IdCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户-收货地址
 *
 * <p>迁移自旧 {@code com.zkl.scm.user.interfaces.controller.ShipAddressController}。
 * 类级路径与方法级路径逐字沿用旧契约, 含旧代码中不带前导斜杠的写法 (如 {@code shipAddress})。</p>
 *
 * <p>迁移补充: 旧实现的详情与分页直连 {@code IShipAddressRepository}, action 层不得依赖仓储端口,
 * 改走领域服务同名能力, 出入参结构不变。旧 {@code @Limit(code=address)} 未迁移, 见迁移报告「鉴权降级」。</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("/user/shipAddress")
@RequiredArgsConstructor
@FuncPermission("用户-收货地址")
public class ShipAddressController {

    private final ShipAddressDomain shipAddressDomain;

    /**
     * 收货地址保存(新增/修改)
     *
     * @param shipAddressReq 收货地址入参(id 为空新增, 非空修改)
     * @return 收货地址ID
     */
    @PostMapping("shipAddressSave")
    @FuncPermission("收货地址保存(新增/修改)")
    public PlatformResult<Long> shipAddressSave(@Validated @RequestBody ShipAddressReq shipAddressReq) {
        shipAddressReq.setIdentity(SecurityUtils.getIdentity());
        shipAddressReq.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(shipAddressDomain.save(shipAddressReq));
    }

    /**
     * 收货地址修改
     *
     * <p>对齐旧 {@code com.zkl.scm.user.interfaces.controller.ShipAddressController#shipAddressEdit}
     * 契约 ({@code POST shipAddressUpdate} → Void); 行为复用 {@code save} 的 id 非空分支
     * (更新 + 默认地址排他), 与旧 {@code shipAddressEdit} 一致。</p>
     *
     * @param shipAddressReq 收货地址入参(id 必填)
     * @return 空结果
     */
    @PostMapping("shipAddressUpdate")
    @FuncPermission("收货地址修改")
    public PlatformResult<Void> shipAddressUpdate(@Validated @RequestBody ShipAddressReq shipAddressReq) {
        if (shipAddressReq.getId() == null) {
            ThrowsException.exception(BaseErrorCode.PARAM.getCode(), "地址ID不能为空");
        }
        shipAddressReq.setIdentity(SecurityUtils.getIdentity());
        shipAddressReq.setAccountId(SecurityUtils.getAccountId());
        shipAddressDomain.save(shipAddressReq);
        return PlatformResult.success();
    }

    /**
     * 收货地址删除
     *
     * @param idListCommand ID 列表
     * @return 空结果
     */
    @PostMapping("shipAddressDelete")
    @FuncPermission("收货地址删除")
    public PlatformResult<Void> shipAddressDelete(@RequestBody IdCommand idListCommand) {
        shipAddressDomain.delete(idListCommand.getIdList());
        return PlatformResult.success();
    }

    /**
     * 收货地址详情
     *
     * @param shipAddressId 收货地址ID
     * @return 收货地址出参
     */
    @GetMapping("shipAddress")
    public PlatformResult<ShipAddressRes> shipAddress(@RequestParam("id") Long shipAddressId) {
        return PlatformResult.success(shipAddressDomain.detail(shipAddressId));
    }

    /**
     * 收货地址分页
     *
     * <p>保留旧语义: 强制按当前登录账号过滤。</p>
     *
     * @param shipAddressQuery 收货地址查询
     * @return 收货地址分页
     */
    @PostMapping("shipAddressPage")
    public PlatformResult<Page<ShipAddressRes>> shipAddressPage(@RequestBody ShipAddressQuery shipAddressQuery) {
        shipAddressQuery.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(shipAddressDomain.pageList(shipAddressQuery));
    }

    /**
     * 查询默认收货地址
     *
     * <p>保留旧语义: 按当前登录态 (账号 + 角色) 取 isDefault 开启的收货地址, 登录态过滤下沉
     * 领域服务内部。旧 {@code @Limit(code=address)} 未迁移, 见迁移报告「鉴权降级」。</p>
     *
     * @return 默认收货地址出参, 无则 null
     */
    @GetMapping("defaultShipAddress")
    public PlatformResult<ShipAddressRes> defaultShipAddress() {
        return PlatformResult.success(shipAddressDomain.defaultShipAddress());
    }
}
