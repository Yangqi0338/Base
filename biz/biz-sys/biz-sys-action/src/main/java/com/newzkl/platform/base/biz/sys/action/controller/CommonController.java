package com.newzkl.platform.base.biz.sys.action.controller;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;

import cn.hutool.core.img.ColorUtil;
import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.qrcode.QrCodeUtil;
import cn.hutool.extra.qrcode.QrConfig;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huaweicloud.sdk.ocr.v1.model.RecognizeBusinessLicenseResponse;
import com.huaweicloud.sdk.ocr.v1.model.RecognizeIdCardResponse;
import com.newzkl.platform.base.biz.sys.action.cmd.SysCmd;
import com.newzkl.platform.base.biz.sys.domain.adapt.api.OcrApi;
import com.newzkl.platform.base.biz.sys.domain.adapt.api.OssTokenApi;
import com.newzkl.platform.base.biz.sys.domain.service.AppVersionDomain;
import com.newzkl.platform.base.biz.sys.domain.service.RegionDomain;
import com.newzkl.platform.base.biz.sys.model.appversion.query.AppVersionQuery;
import com.newzkl.platform.base.biz.sys.model.appversion.vo.AppVersionVO;
import com.newzkl.platform.base.biz.sys.model.region.req.RegionReq;
import com.newzkl.platform.base.biz.sys.model.region.vo.Area;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Base64;
import java.util.List;

/**
 * 平台-公共控制器
 *
 * @author KC
 */
@RestController
@RequestMapping("/admin/common")
@RequiredArgsConstructor
@Validated
@FuncPermission("平台公共")
public class CommonController {

    private final RegionDomain regionDomain;
    private final AppVersionDomain appVersionDomain;
    private final OssTokenApi ossTokenApi;
    private final OcrApi ocrApi;

    /**
     * 枚举消息
     *
     * @return 空结果
     */
    @GetMapping("/enumInfo")
    @ApiPending
    public PlatformResult<Void> enumInfo() {
        return PlatformResult.success();
    }

    /**
     * 获取地址信息
     *
     * @return 区域树 JSON 串
     */
    @GetMapping("/getRegion")
    public PlatformResult<String> getRegion() {
        return PlatformResult.success(regionDomain.getRegion());
    }

    /**
     * 获取地址信息 (业务版)
     *
     * <p>能力缺失提示: 入参 {@code operatorFilter=1} 表示"按运营商已开通区域打标"
     * ({@code flag=1}), 该能力依赖运营商域 RPC, Base 当前无对应出站端口, 未实现。
     * 传 1 时本端点返回的是<b>未按运营商打标</b>的区域树 (不抛错, 仅打 warn 日志);
     * 若同时传了 {@code flagRemove=1}, 则因为无标记可剔, 返回结果为完整区域树。
     * 其余分支 (父编码过滤 / {@code matchStrList} 名称匹配打标 / {@code flagRemove} 剔除 /
     * {@code flatten} 平展) 与旧实现等价。详见 {@code RegionDomainImpl} 内
     * {@code TODO[cross-service]}</p>
     *
     * @param req 区域查询入参
     * @return 区域列表
     */
    @PostMapping("/getBusinessRegion")
    public PlatformResult<List<Area>> getBusinessRegion(@RequestBody RegionReq req) {
        return PlatformResult.success(regionDomain.getBusinessRegion(req));
    }

    /**
     * 获取七牛云上传凭证
     *
     * <p>7 个前端仓均在用的高频端点。{@code data} 为上传凭证串本身</p>
     *
     * @return 七牛上传凭证
     */
    @GetMapping("/pictureUpToken")
    public PlatformResult<Object> pictureUpToken() {
        return PlatformResult.success(ossTokenApi.uploadToken());
    }

    /**
     * 身份证识别
     *
     * <p>gys-admin 3 处在用。经华为云 OCR SDK 识别身份证图片, SDK 调用下沉至
     * {@code infrastructure/gateway} 的 {@code HuaweiOcrGateway}, controller 只经
     * {@code OcrApi} 出站端口调用。</p>
     *
     * <p>安全提示: 硬编码凭证曾泄漏在 git 历史, 上线前应轮换。</p>
     *
     * @param stringObj 身份证图片 URL 载体
     * @return 三方识别结果
     */
    @PostMapping("/ocrIdentify")
    public PlatformResult<RecognizeIdCardResponse> ocrIdentify(@RequestBody SysCmd.StringObj stringObj) {
        return PlatformResult.success(ocrApi.recognizeIdCard(stringObj.getString()));
    }

    /**
     * 营业执照识别
     *
     * <p>经华为云 OCR SDK 识别营业执照图片, SDK 调用下沉 {@code infrastructure/gateway} 的
     * {@code HuaweiOcrGateway}, controller 只经 {@code OcrApi} 出站端口调用; 识别结果里的
     * 注册地址由 {@code RegionDomain} 反查行政区域编码, 剥去命中的区域名后回填, 顶层追加
     * {@code areaCode} 编码列表</p>
     *
     * <p>安全提示: 硬编码凭证曾泄漏在 git 历史, 上线前应轮换</p>
     *
     * @param stringObj 营业执照图片 URL 载体
     * @return 三方识别结果 (含反查区域编码)
     */
    @PostMapping("/businessIdentify")
    public PlatformResult<RecognizeBusinessLicenseRes> businessIdentify(@RequestBody SysCmd.StringObj stringObj) {
        Pair<RecognizeBusinessLicenseResponse, List<Integer>> pair = regionDomain.businessIdentify(stringObj.getString());
        RecognizeBusinessLicenseResponse key = pair.getKey();
        if (key == null) {
            return PlatformResult.success();
        }
        RecognizeBusinessLicenseRes res = TransferUtils.transfer(key, RecognizeBusinessLicenseRes.class);
        res.setAreaCode(pair.getValue());
        return PlatformResult.success(res);
    }

    @EqualsAndHashCode(callSuper = true)
    @Data
    public static class RecognizeBusinessLicenseRes extends RecognizeBusinessLicenseResponse {

        private List<Integer> areaCode;

    }

    /**
     * 查询 app 版本列表
     *
     * <p>TODO[auth-defer]: 旧实现带 {@code @Limit(app_manage, get)}, 鉴权注解整体延后,
     * 暂由网关侧兜住。</p>
     *
     * @param req 查询条件
     * @return app 版本分页
     */
    @PostMapping("/queryAppVersionList")
    @ApiPending
    public PlatformResult<Page<AppVersionVO>> queryAppVersionList(@RequestBody AppVersionQuery req) {
        return PlatformResult.success(appVersionDomain.queryAppVersionList(req));
    }

    /**
     * 保存 app 版本信息
     *
     * <p>TODO[auth-defer]: 旧实现带 {@code @Limit(app_manage, set)}, 鉴权注解整体延后,
     * 暂由网关侧兜住。</p>
     *
     * @param appVersion app 版本视图对象
     * @return 空结果
     */
    @PostMapping("/saveAppVersion")
    @FuncPermission("保存app版本")
    @ApiPending
    public PlatformResult<Void> saveAppVersion(@RequestBody AppVersionVO appVersion) {
        appVersionDomain.saveAppVersion(appVersion);
        return PlatformResult.success();
    }

    /**
     * 查询 app 最新版本
     *
     * <p>TODO[auth-defer]: 旧实现带 {@code @Limit(app_manage, get)}, 鉴权注解整体延后,
     * 暂由网关侧兜住。</p>
     *
     * @param appName app 名称
     * @return app 版本视图对象
     */
    @PostMapping("/queryAppNewVersion/{appName}")
    @ApiPending
    public PlatformResult<AppVersionVO> queryAppNewVersion(@PathVariable String appName) {
        return PlatformResult.success(appVersionDomain.queryAppNewVersion(appName));
    }

    /**
     * 生成二维码
     *
     * <p>渲染 600x600 无白边二维码 PNG, base64 编码后以 {@code text/plain} 直写响应体,
     * 由前端拿 base64 串自行渲染。</p>
     *
     * @param content   二维码内容, 不可为空
     * @param foreColor 前景色 (可选), 十六进制或颜色名, 由 hutool {@code ColorUtil} 解析
     * @param response  servlet 响应, 直接写出 base64 串
     * @throws IOException 写出响应流失败时抛出
     */
    @GetMapping("/generateQrCode")
    public void generateQrCode(@NotBlank(message = "内容不能为空") @RequestParam(name = "content") String content,
                               @RequestParam(name = "foreColor", required = false) String foreColor,
                               HttpServletResponse response) throws IOException {
        QrConfig config = new QrConfig(600, 600);
        config.setMargin(0);
        if (StrUtil.isNotBlank(foreColor)) {
            config.setForeColor(ColorUtil.getColor(foreColor));
        }
        try (PrintWriter out = response.getWriter()) {
            byte[] bytes = QrCodeUtil.generatePng(content, config);
            String base64Str = Base64.getEncoder().encodeToString(bytes);
            response.setContentType("text/plain");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Pragma", "no-cache");
            response.setHeader("Cache-Control", "no-cache");
            response.setDateHeader("Expires", 0);
            out.write(base64Str);
            out.flush();
        } catch (Exception e) {
            response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            response.getWriter().write("二维码生成失败：" + e.getMessage());
        }
    }
}
