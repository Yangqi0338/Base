package com.newzkl.platform.base.biz.sys.action.controller;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.facade.SupplierLoginInfoVO;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 匿名接口控制器
 *
 * <p>无需登录、无需权限校验的对外只读接口集中于此; 类上不挂 {@code @FuncPermission}, 鉴权放行走
 * Nacos {@code platform.secure.skipUrl} (需配置 {@code /anon/**}); 对应的管理端读写入口在
 * {@link ConfigController} {@code /admin/config/supplierLoginInfoGet|supplierLoginInfoSet}</p>
 *
 * @author noah
 */
@RestController("anonymousController")
@RequestMapping("/anon")
@RequiredArgsConstructor
@Slf4j
public class AnonymousController {

    private final DictDomain dictDomain;

    /**
     * 供应商登录页信息获取 (匿名)
     *
     * @return 供应商登录页信息, 字典未配置或解析失败时返回全空对象
     */
    @PostMapping("/supplierLoginInfoGet")
    public PlatformResult<SupplierLoginInfoVO> supplierLoginInfoGet() {
        DictRes dictRes = dictDomain.dictVOByCode(DictEnum.Key.SUPPLIER_LOGIN_INFO.getCode());
        if (dictRes == null || StrUtil.isEmpty(dictRes.getValue())) {
            return PlatformResult.success(new SupplierLoginInfoVO());
        }
        try {
            return PlatformResult.success(JSONUtil.toBean(dictRes.getValue(), SupplierLoginInfoVO.class));
        } catch (Exception e) {
            log.warn("[sys][anon] 供应商登录页信息字典值解析失败, 返回空配置", e);
            return PlatformResult.success(new SupplierLoginInfoVO());
        }
    }
}
