package com.newzkl.platform.base.biz.ai.infrastructure.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
/**
 * 视频生成槽位
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_video_slot")
@TableIndexes({
        @TableIndex(name = "taskNo_unique", type = IndexTypeEnum.UNIQUE, fields = {"taskNo"}),
        @TableIndex(name = "slotNo_unique", type = IndexTypeEnum.UNIQUE, fields = {"slotNo"}),
        @TableIndex(name = "held", fields = {"released"})
})
public class AiVideoSlotDO extends BaseDO {
    /**
     * 全局槽位编号
     * @ext 取值 1 至全局上限，释放后为空以保留占用历史
     */
    private Integer slotNo;
    /**
     * 平台任务号
     */
    @ColumnNotNull
    @ColumnType(length = 64)
    private String taskNo;
    /**
     * 是否已经释放
     */
    @ColumnNotNull
    private Integer released;
}
