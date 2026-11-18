package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuTagDO;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 商品标签数据访问
 */
@Mapper
public interface SpuTagDAO extends BaseMapper<SpuTagDO> {
    /**
     * 按唯一关系批量幂等维护
     * @param tags 命中结果
     * @return 受影响行数
     */
    @Insert("""
            <script>
            INSERT INTO spu_tag (id, spu_id, tag_code, effective_time, expire_time,
                                 evaluated_time, create_time)
            VALUES
            <foreach collection="tags" item="tag" separator=",">
                (#{tag.id}, #{tag.spuId}, #{tag.tagCode}, #{tag.effectiveTime}, #{tag.expireTime},
                 #{tag.evaluatedTime}, CURRENT_TIMESTAMP)
            </foreach>
            ON DUPLICATE KEY UPDATE effective_time=VALUES(effective_time),
                expire_time=VALUES(expire_time), evaluated_time=VALUES(evaluated_time)
            </script>
            """)
    int upsertBatch(@Param("tags") List<SpuTagDO> tags);
}
