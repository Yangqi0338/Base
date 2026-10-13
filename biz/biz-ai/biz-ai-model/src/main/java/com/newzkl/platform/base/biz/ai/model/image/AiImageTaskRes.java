package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 生图任务结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageTaskRes {

    /**
     * 本平台任务号
     */
    private String taskNo;

    /**
     * 场景卡片
     */
    private AiEnum.ImageScene scene;

    /**
     * 任务状态
     */
    private AiEnum.TaskStatus status;

    /**
     * 状态展示名
     */
    private String statusName;

    /**
     * 生成图片地址列表
     * @ext 取转存后的我方存储地址; 生成中/转存中/失败为空
     */
    private List<String> imageUrls;

    /**
     * 失败原因
     */
    private String errorMsg;

    /**
     * 冻结消耗快照
     */
    private Money cost;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
