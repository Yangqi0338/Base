package com.newzkl.platform.base.biz.sys.infrastructure.gateway;

import cn.hutool.json.JSONUtil;
import com.huaweicloud.sdk.core.exception.ConnectionException;
import com.huaweicloud.sdk.core.exception.RequestTimeoutException;
import com.huaweicloud.sdk.core.exception.ServiceResponseException;
import com.huaweicloud.sdk.ocr.v1.OcrClient;
import com.huaweicloud.sdk.ocr.v1.model.BusinessLicenseRequestBody;
import com.huaweicloud.sdk.ocr.v1.model.IdCardRequestBody;
import com.huaweicloud.sdk.ocr.v1.model.RecognizeBusinessLicenseRequest;
import com.huaweicloud.sdk.ocr.v1.model.RecognizeBusinessLicenseResponse;
import com.huaweicloud.sdk.ocr.v1.model.RecognizeIdCardRequest;
import com.huaweicloud.sdk.ocr.v1.model.RecognizeIdCardResponse;
import com.newzkl.platform.base.biz.sys.domain.adapt.api.OcrApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 华为云 OCR 识别网关
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HuaweiOcrGateway implements OcrApi {

    private final OcrClient ocrClient;

    @Override
    public RecognizeIdCardResponse recognizeIdCard(String imageUrl) {
        RecognizeIdCardRequest request = new RecognizeIdCardRequest();
        IdCardRequestBody body = new IdCardRequestBody();
        body.withUrl(imageUrl);
        request.withBody(body);
        try {
            return ocrClient.recognizeIdCard(request);
        } catch (ConnectionException | RequestTimeoutException e) {
            log.error("[HuaweiOcrGateway] 身份证识别连接/超时失败, url={}", imageUrl, e);
        } catch (ServiceResponseException e) {
            log.error("[HuaweiOcrGateway] 身份证识别服务异常, url={}, httpStatus={}, errorCode={}, errorMsg={}",
                    imageUrl, e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg(), e);
        }
        return null;
    }

    @Override
    public RecognizeBusinessLicenseResponse recognizeBusinessLicense(String imageUrl) {
        RecognizeBusinessLicenseRequest request = new RecognizeBusinessLicenseRequest();
        BusinessLicenseRequestBody body = new BusinessLicenseRequestBody();
        body.withUrl(imageUrl);
        request.withBody(body);
        try {
            return ocrClient.recognizeBusinessLicense(request);
        } catch (ConnectionException | RequestTimeoutException e) {
            log.error("[HuaweiOcrGateway] 营业执照识别连接/超时失败, url={}", imageUrl, e);
        } catch (ServiceResponseException e) {
            log.error("[HuaweiOcrGateway] 营业执照识别服务异常, url={}, httpStatus={}, errorCode={}, errorMsg={}",
                    imageUrl, e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg(), e);
        }
        return null;
    }
}
