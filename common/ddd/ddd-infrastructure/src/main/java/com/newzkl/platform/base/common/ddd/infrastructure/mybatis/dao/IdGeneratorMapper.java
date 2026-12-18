package com.newzkl.platform.base.common.ddd.infrastructure.mybatis.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.IdGeneratorDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * id_generator 号段表 Mapper
 *
 * @author KC
 */
@Mapper
public interface IdGeneratorMapper extends BaseMapper<IdGeneratorDO> {
    String MEMBER_PREFIX = "MEMBER_NO:";

    /** 唯一键前缀区间只包含逐号明细，不包含 MEMBER_NO 号段行。 */
    @Select("SELECT SUBSTRING_INDEX(generator_key, ':', -1) FROM id_generator "
            + "WHERE generator_key > CONCAT('" + MEMBER_PREFIX + "', #{cursor}) "
            + "AND generator_key LIKE 'MEMBER!_NO:%' ESCAPE '!' ORDER BY generator_key LIMIT 5000")
    List<String> memberNumbersAfter(@Param("cursor") String cursor);

    @Insert("""
            <script>
            INSERT INTO id_generator (id, generator_key, current_value, used_count, update_time) VALUES
            <foreach collection="rows" item="row" separator=",">
                (#{row.id}, #{row.generatorKey}, 1, 1, NOW())
            </foreach>
            ON DUPLICATE KEY UPDATE generator_key = generator_key
            </script>
            """)
    int recordMemberNumbers(@Param("rows") List<IdGeneratorDO> rows);
}
