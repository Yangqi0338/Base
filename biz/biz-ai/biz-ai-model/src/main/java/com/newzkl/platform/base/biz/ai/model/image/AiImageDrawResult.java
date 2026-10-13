package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 生图供应商查询结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageDrawResult {

    /**
     * 供应商任务状态
     */
    private AiEnum.ImageDrawStatus status;

    /**
     * 生成图片地址列表
     */
    private List<String> imageUrls;

    /**
     * 供应商原始状态值
     */
    private Integer providerStatus;

    /**
     * 供应商原始结果 JSON
     */
    private String detailJson;

    /**
     * 失败原因
     */
    private String errorMsg;
}
