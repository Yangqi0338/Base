package com.newzkl.platform.base.biz.sys.domain.adapt.api;

import com.huaweicloud.sdk.ocr.v1.model.RecognizeBusinessLicenseResponse;
import com.huaweicloud.sdk.ocr.v1.model.RecognizeIdCardResponse;

/**
 * OCR 识别出站端口
 *
 * @author KC
 */
public interface OcrApi {

    /**
     * 身份证识别
     *
     * @param imageUrl 身份证图片 URL
     * @return 三方识别结果 (已转为通用结构); 识别失败返回 {@code null}
     */
    RecognizeIdCardResponse recognizeIdCard(String imageUrl);

    /**
     * 营业执照识别
     *
     * <p>SDK 细节 (含 {@code RecognizeBusinessLicenseResponse}) 全落 gateway, 端口不出现 SDK 类型;
     * 出参转为通用结构 (形状 {@code {result:{...}}}), 供上层做地址反查区域码</p>
     *
     * @param imageUrl 营业执照图片 URL
     * @return 三方识别结果 (已转为通用结构), 识别失败返回 {@code null}
     */
    RecognizeBusinessLicenseResponse recognizeBusinessLicense(String imageUrl);
}
