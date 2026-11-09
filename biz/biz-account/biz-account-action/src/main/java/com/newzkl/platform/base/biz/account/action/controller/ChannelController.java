package com.newzkl.platform.base.biz.account.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.biz.account.application.service.ChannelService;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.model.dto.ChannelDTO;
import com.newzkl.platform.base.biz.account.model.req.BIOperatorQuery;
import com.newzkl.platform.base.biz.account.model.req.ChannelReq;
import com.newzkl.platform.base.biz.account.model.res.ChannelDropdownRes;
import com.newzkl.platform.base.biz.account.model.res.ChannelRes;
import com.newzkl.platform.base.biz.account.model.vo.ChannelMiniFinanceVO;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户-渠道商
 *
 * @author KC
 */
@Slf4j
@RestController
@RequestMapping("/user/channel")
@RequiredArgsConstructor
@FuncPermission("用户-渠道商")
public class ChannelController {

    private final ChannelClientDomain channelClientDomain;
    private final ChannelService channelService;

    /**
     * 渠道商保存（新增或修改）
     *
     * <p>根据 id 是否为空判断新增还是修改。鉴权逻辑：</p>
     * <ul>
     *   <li>新增：仅 ADMIN 可新增</li>
     *   <li>修改：ADMIN 必须显式传 ID；CHANNEL/MMT_CHANNEL 强制使用当前登录账号 ID</li>
     * </ul>
     *
     * @param req 渠道商保存请求
     * @return 账号 ID
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/save")
    @FuncPermission("渠道商保存")
    public PlatformResult<Long> save(@RequestBody @Validated ChannelReq req) {
        // 新增模式：仅 ADMIN 可新增
        if (req.getId() == null) {
            if (AccountEnum.Client.ADMIN != SecurityUtils.getClient()) {
                throw new IllegalArgumentException("仅平台管理员可新增渠道商");
            }
            log.info("新增渠道商");
        } else {
            // 修改模式：鉴权逻辑
            log.info("修改渠道商，id: {}", req.getId());
            if (AccountEnum.Client.ADMIN == SecurityUtils.getClient()) {
                CommonUtil.validate(req, ChannelReq::getId);
            } else if (AccountEnum.Identity.CHANNEL == SecurityUtils.getIdentity()) {
                req.setId(SecurityUtils.getAccountId());
            }
        }

        Long accountId = channelService.channelSave(req);
        return PlatformResult.success(accountId);
    }

    public static void main(String[] args) {
        ChannelReq req = new ChannelReq();
        CommonUtil.validate(req, ChannelReq::getId);
    }

    /**
     * 渠道商纯净详情
     *
     * @param id 渠道商账号ID, 不传取当前登录账号
     * @return 渠道商纯净视图
     * @ext 主数据 channel (无副数据)
     */
    @GetMapping("/base")
    @ApiPending
    public PlatformResult<ChannelDTO> channelBase(@RequestParam(value = "id", required = false) Long id) {
        Long channelId = id == null ? SecurityUtils.getAccountId() : id;
        return PlatformResult.success(channelClientDomain.channelBase(channelId));
    }

    /**
     * 渠道商详情
     *
     * @param id 渠道商账号ID, 不传取当前登录账号
     * @return 渠道商聚合视图
     * @ext 主数据 channel / 副数据 account
     *      {@code AccountController.identityDetail}(主 account / 副身份) 相反, 两者不可互相替代
     */
    @GetMapping("channel")
    public PlatformResult<ChannelRes> channel(@RequestParam(value = "id", required = false) Long id) {
        Long channelId = id == null ? SecurityUtils.getAccountId() : id;
        return PlatformResult.success(channelClientDomain.channel(channelId));
    }

    /**
     * 小程序的财务汇总
     *
     * @return
     */
    @PostMapping("/miniFinanceVO")
    public PlatformResult<ChannelMiniFinanceVO> channelMiniFinanceVO(@Validated @RequestBody BIOperatorQuery query) {
        query.setAccountId(SecurityUtils.getAccountId());


        ChannelMiniFinanceVO miniFinanceVO = channelClientDomain.channelMiniFinanceVO(query);
        return PlatformResult.success(miniFinanceVO);
    }

    /**
     * 渠道商筛选下拉
     *
     * <p>专供筛选条件下拉框: 只回 id/client/identity/name 四字段, 全量不分页,
     * name 支持模糊过滤。覆盖 CHANNEL 与 MMT_CHANNEL, 多身份账号按身份多行</p>
     *
     * @param name 渠道商名称关键字, 可空
     * @return 渠道商下拉行列表
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @GetMapping("/dropdown")
    public PlatformResult<List<ChannelDropdownRes>> channelDropdown(
            @RequestParam(value = "name", required = false) String name) {
        return PlatformResult.success(channelClientDomain.channelDropdown(name));
    }
}
