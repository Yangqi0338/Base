package com.newzkl.platform.base.biz.tenant.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.tenant.action.cmd.TenantCmd;
import com.newzkl.platform.base.biz.tenant.domain.TenantDomain;
import com.newzkl.platform.base.biz.tenant.model.dto.TenantInitFilesDTO;
import com.newzkl.platform.base.biz.tenant.model.req.TenantCreateReq;
import com.newzkl.platform.base.biz.tenant.model.req.TenantQuery;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSaveReq;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantInitConfigVO;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 租户管理接口 (仅总平台可用)
 *
 * @author KC
 */
@RestController
@RequestMapping("/tenant")
@RequiredArgsConstructor
@RoleLimit(client= AccountEnum.Client.ADMIN)
public class TenantController {

    private static final String ZIP_FORMAT = "zip";

    private final TenantDomain tenantDomain;

    /**
     * 创建租户
     */
    @PostMapping("create")
    @DistributedLock(key = "'account:phone:' + #req.phone", waitTime = 10, leaseTime = 30)
    public PlatformResult<Long> create(@RequestBody @Valid TenantCreateReq req) {
        return PlatformResult.success(tenantDomain.create(req));
    }

    /**
     * 更新租户
     */
    @PostMapping("update")
    public PlatformResult<Void> update(@RequestBody @Valid TenantSaveReq req) {
        tenantDomain.update(req);
        return PlatformResult.success();
    }

    /**
     * 删除租户 (逻辑删除)
     */
    @GetMapping("delete")
    public PlatformResult<Void> delete(@RequestParam Long id) {
        tenantDomain.delete(id);
        return PlatformResult.success();
    }

    /**
     * 查询租户详情
     */
    @GetMapping("detail")
    public PlatformResult<TenantVO> detail(@RequestParam Long id) {
        return PlatformResult.success(tenantDomain.detail(id));
    }

    /**
     * 分页查询租户列表
     */
    @PostMapping("page")
    public PlatformResult<Page<TenantVO>> page(@RequestBody TenantQuery query) {
        return PlatformResult.success(tenantDomain.page(query));
    }

    /**
     * 充值采购金
     */
    @PostMapping("recharge")
    public PlatformResult<Void> recharge(@RequestBody @Valid TenantCmd.RechargeReq req) {
        tenantDomain.recharge(req.getId(), req.getAmount());
        return PlatformResult.success();
    }

    /**
     * 扣减采购金
     */
    @PostMapping("deduct")
    public PlatformResult<Void> deduct(@RequestBody @Valid TenantCmd.DeductReq req) {
        tenantDomain.deduct(req.getId(), req.getAmount(), req.getDescription());
        return PlatformResult.success();
    }

    /**
     * 获取新租户初始化配置
     *
     * @param id 租户 ID
     * @param request 当前请求
     * @return 租户初始化信息及部署包下载地址
     */
    @GetMapping(value = "initConfig", params = "format!=" + ZIP_FORMAT)
    public PlatformResult<TenantInitConfigVO> initConfig(@RequestParam Long id, HttpServletRequest request) {
        TenantInitConfigVO config = tenantDomain.getInitConfig(id);
        config.setDownloadUrl(request.getRequestURI() + "?id=" + id + "&format=" + ZIP_FORMAT);
        return PlatformResult.success(config);
    }

    /**
     * 下载分发初始化部署包
     *
     * @param id 租户 ID
     * @param response ZIP 附件响应
     * @throws IOException 写出部署包失败
     */
    @GetMapping(value = "initConfig", params = "format=" + ZIP_FORMAT)
    public void downloadInitZip(@RequestParam Long id, HttpServletResponse response) throws IOException {
        TenantInitFilesDTO files = tenantDomain.getInitFiles(id);
        String disposition = ContentDisposition.attachment().filename("tenant-" + id + "-init.zip").build().toString();
        response.setContentType("application/zip");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, disposition);
        response.setHeader(HttpHeaders.CACHE_CONTROL, CacheControl.noStore().getHeaderValue());
        try (ZipOutputStream zip = new ZipOutputStream(StreamUtils.nonClosing(response.getOutputStream()),
                StandardCharsets.UTF_8)) {
            writeZipEntry(zip, "init.sql", files.sql());
            writeZipEntry(zip, "scm.yml", files.yaml());
        }
    }

    private static void writeZipEntry(ZipOutputStream zip, String filename, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(filename));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
