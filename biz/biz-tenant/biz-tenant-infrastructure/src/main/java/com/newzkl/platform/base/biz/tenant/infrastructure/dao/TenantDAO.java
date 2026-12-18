package com.newzkl.platform.base.biz.tenant.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.tenant.infrastructure.entity.TenantDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 渠道平台客户 (租户) 数据访问接口
 *
 * @author KC
 */
@Mapper
public interface TenantDAO extends BaseMapper<TenantDO> {

    /**
     * 按请求域名查询租户
     *
     * @param domain 请求域名
     * @return 匹配的租户，未找到返回 null
     */
    @Select("""
            SELECT * FROM tenant
            WHERE del_flag = 0
              AND FIND_IN_SET(LOWER(#{domain}), REPLACE(REPLACE(LOWER(request_domain), ' ', ''), ';', ',')) > 0
            LIMIT 1
            """)
    TenantDO selectByRequestDomain(@Param("domain") String domain);

    /**
     * 按编码查询租户
     *
     * @param code 租户编码
     * @return 租户 ID，不存在时返回 null
     */
    @Select("SELECT id FROM tenant WHERE code = #{code} LIMIT 1")
    Long selectIdByCode(@Param("code") String code);

    /**
     * 按渠道 ID 查询租户
     *
     * @param channelId 渠道 ID
     * @return 租户，不存在时返回 null
     */
    @Select("SELECT * FROM tenant WHERE channel_id = #{channelId} AND del_flag = 0 LIMIT 1")
    TenantDO selectByChannelId(@Param("channelId") Long channelId);

    /**
     * 锁定渠道关联的有效租户，串行化该租户的渠道采购金初始化及扣款。
     *
     * @param channelId 渠道账号 ID
     * @return 有效租户，不存在时返回 null
     */
    @Select("SELECT id, name FROM tenant WHERE channel_id = #{channelId} AND del_flag = 0 LIMIT 1 FOR UPDATE")
    TenantDO selectByChannelIdForUpdate(@Param("channelId") Long channelId);
}
