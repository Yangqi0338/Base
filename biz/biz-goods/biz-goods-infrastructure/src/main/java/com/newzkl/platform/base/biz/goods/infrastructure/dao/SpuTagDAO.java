package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuTagDO;
import org.apache.ibatis.annotations.*;

/**
 * 商品标签数据访问
 */
@Mapper
public interface SpuTagDAO extends BaseMapper<SpuTagDO> {
    /**
     * 按唯一关系幂等维护
     * @param tag 命中结果
     * @return 受影响行数
     */
    @Insert("""
            INSERT INTO spu_tag (id, spu_id, tag_code, effective_time, expire_time,
                                 evaluated_time, create_time)
            VALUES (#{id}, #{spuId}, #{tagCode}, #{effectiveTime}, #{expireTime},
                    #{evaluatedTime}, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE effective_time=VALUES(effective_time),
                expire_time=VALUES(expire_time), evaluated_time=VALUES(evaluated_time)
            """)
    int upsert(SpuTagDO tag);
}
