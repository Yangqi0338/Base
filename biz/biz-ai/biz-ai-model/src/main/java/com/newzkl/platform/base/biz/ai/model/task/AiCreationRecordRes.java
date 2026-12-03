package com.newzkl.platform.base.biz.ai.model.task;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 创作记录查询结果
 *
 * <p>生图与生视频共用同一展示模型, 差异由业务类型与产出字段承载</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiCreationRecordRes {

    /**
     * 本平台任务号
     */
    private String taskNo;

    /**
     * 业务类型
     * @ext 生图 / 生视频, 前端据此渲染记录卡片类型标签
     */
    private AiEnum.TaskBizType bizType;

    /**
     * 场景代码
     */
    private String scene;

    /**
     * 场景展示名
     */
    private String sceneName;

    /**
     * 模板类目（使用场景）
     * @ext 前端选择模板类目传入，AI 创建保存在任务，供前端转素材时携带
     */
    private AiEnum.PromptCategory category;

    /**
     * 关联商品主键
     * @ext 取任务请求参数快照, 未关联商品为空
     */
    private Long spuId;

    /**
     * 模型名称
     * @ext 查询时回填, 非任务落库快照
     */
    private String modelName;

    /**
     * 提示词
     * @ext 取任务请求参数快照, 解析失败或缺失为空
     */
    private String prompt;

    /**
     * 任务状态
     */
    private AiEnum.TaskStatus status;

    /**
     * 状态展示名
     */
    private String statusName;

    /**
     * 生图结果地址列表
     * @ext 取我方存储地址; 转存完成前与生视频任务为空
     */
    private List<String> imageUrls;

    /**
     * 生视频结果地址
     * @ext 取我方存储地址; 生图任务为空
     */
    private String videoUrl;

    /**
     * 生视频水印版地址
     * @ext 生图任务为空
     */
    private String watermarkedVideoUrl;

    /**
     * 生视频封面地址
     * @ext 生图任务为空
     */
    private String coverUrl;

    /**
     * 视频实际时长
     * @ext 单位秒; 生图任务为空
     */
    private Long duration;

    /**
     * 失败原因
     */
    private String errorMsg;

    /**
     * 冻结消耗算力
     */
    private Long cost;

    /**
     * 是否已转入素材库
     * @ext 任务产出中任一地址已登记为 AI 来源素材即为 true, 无产出或未导入为 false
     */
    private Boolean materialUploaded;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
