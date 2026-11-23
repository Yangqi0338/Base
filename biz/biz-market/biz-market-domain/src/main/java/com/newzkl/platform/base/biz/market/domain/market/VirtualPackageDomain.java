package com.newzkl.platform.base.biz.market.domain.market;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.market.VirtualPackageDTO;
import com.newzkl.platform.base.biz.market.model.query.market.VirtualPackageQuery;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageCreateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageStateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageUpdateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.VirtualPackageRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;

import java.util.List;

/**
 * 通用套餐领域服务
 */
public interface VirtualPackageDomain {

    /**
     * 新增套餐
     *
     * @param req 新增入参
     */
    void create(VirtualPackageCreateReq req);

    /**
     * 修改套餐
     *
     * @param req 修改入参
     */
    void update(VirtualPackageUpdateReq req);

    /**
     * 启停套餐
     *
     * <p>删除即停用: 停用后三方可售列表不再返回, 平台仍可查询</p>
     *
     * @param req 启停入参
     */
    void changeState(VirtualPackageStateReq req);

    /**
     * 平台分页查询
     *
     * @param req 查询入参
     * @return 套餐分页
     */
    Page<VirtualPackageRes> page(VirtualPackageQuery req);

    /**
     * 平台详情
     *
     * @param id 套餐ID
     * @return 套餐详情
     */
    VirtualPackageRes detail(Long id);

    /**
     * 按ID取套餐, 不存在时抛业务异常
     *
     * @param id 套餐ID
     * @return 套餐数据
     */
    VirtualPackageDTO get(Long id);

    /**
     * 按类型查询全部套餐 ID
     *
     * <p>账号+类型限购统计使用, 包含停用套餐, 避免历史购买漏计</p>
     *
     * @param packageType 套餐类型
     * @return 套餐 ID 列表
     */
    List<Long> listPackageIds(PackageEnum.Type packageType);

    /**
     * 供应商/渠道商可售分页
     *
     * @param req 查询入参, 身份与状态由调用方注入
     * @return 可售套餐分页
     */
    Page<VirtualPackageRes> salePage(VirtualPackageQuery req);

    /**
     * 供应商/渠道商可售详情
     *
     * @param id        套餐ID
     * @param accountId 当前账号ID
     * @param identity  当前身份
     * @return 套餐详情
     */
    VirtualPackageRes saleDetail(Long id, Long accountId, AccountEnum.Identity identity);

    /**
     * 当前账号在套餐限购维度下的已购次数
     *
     * @param accountId  账号ID
     * @param identity   当前身份
     * @param packageDTO 套餐
     * @return 已购次数
     */
    long purchasedCount(Long accountId, AccountEnum.Identity identity, VirtualPackageDTO packageDTO);
}
