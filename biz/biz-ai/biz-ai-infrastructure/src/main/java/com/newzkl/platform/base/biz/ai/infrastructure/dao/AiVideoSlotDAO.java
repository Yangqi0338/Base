package com.newzkl.platform.base.biz.ai.infrastructure.dao;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiVideoSlotDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;
/**
 * 视频槽位数据访问
 */
@Mapper
public interface AiVideoSlotDAO extends BaseMapper<AiVideoSlotDO> {
    /**
     * 查询生成占用数量
     * @return 当前占用数
     */
    @Select("SELECT COUNT(*) FROM ai_video_slot WHERE released = 0")
    int countHeld();
    /**
     * 释放指定槽位
     * @param taskNo 平台任务号
     * @return 首次释放行数
     */
    @Update("UPDATE ai_video_slot SET released = 1, slot_no = NULL WHERE task_no = #{taskNo} AND released = 0")
    int release(@Param("taskNo") String taskNo);
}
