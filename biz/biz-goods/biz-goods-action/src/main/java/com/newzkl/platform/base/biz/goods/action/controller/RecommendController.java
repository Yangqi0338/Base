package com.newzkl.platform.base.biz.goods.action.controller;

import com.newzkl.platform.base.biz.goods.action.cmd.RecommendCmd;
import com.newzkl.platform.base.biz.goods.domain.recommend.service.RecommendDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.recommend.RecommendGoodsVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品-推荐位控制器
 *
 * <p>好物推荐 / 超值团购两个推荐位共用本套接口, 以 type 区分。</p>
 */
@RestController
@RequestMapping("/goods/recommend")
@RequiredArgsConstructor
@Slf4j
@FuncPermission("推荐位管理")
public class RecommendController {

    private final RecommendDomain recommendDomain;

    /**
     * 保存推荐位商品
     *
     * <p>全量覆盖: 每次传该类型下全部商品, 顺序即展示顺序。</p>
     *
     * @param command 保存命令
     * @return 空结果
     */
    @PostMapping("recommendSave")
    @FuncPermission("推荐位保存")
    public PlatformResult<Void> recommendSave(@Validated @RequestBody RecommendCmd.SaveCommand command) {
        recommendDomain.recommendSave(command.getType(), command.getSpuIdList());
        return PlatformResult.success();
    }

    /**
     * 清空推荐位
     *
     * @param command 清空命令
     * @return 空结果
     */
    @PostMapping("recommendClear")
    @FuncPermission("推荐位清空")
    public PlatformResult<Void> recommendClear(@Validated @RequestBody RecommendCmd.ClearCommand command) {
        recommendDomain.recommendClear(command.getType());
        return PlatformResult.success();
    }

    /**
     * 推荐位商品列表
     *
     * <p>运营端回显用, 按 sort 升序, 含 SPU 展示信息。</p>
     *
     * @param command 查询命令
     * @return 推荐位商品列表
     */
    @PostMapping("recommendList")
    @FuncPermission("推荐位查询")
    public PlatformResult<List<RecommendGoodsVO>> recommendList(@Validated @RequestBody RecommendCmd.ListCommand command) {
        return PlatformResult.success(recommendDomain.recommendList(command.getType()));
    }
}
