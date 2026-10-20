package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.VideoDO;
import com.newzkl.platform.base.biz.content.model.video.query.VideoQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 视频 DAO
 *
 * <p>迁移自旧 {@code com.zkl.scm.admin.infrastructure.dao.VideoDAO}。类名加 {@code Content}
 * 域前缀以规避跨域 mapper bean 重名。</p>
 *
 * <p><b>旧自定义 XML 未迁移</b>: 旧 {@code VideoDAO.xml} 的 {@code selectVideoPage} 靠
 * {@code LEFT JOIN scm_goods.store_target_interaction_stat} 跨库取点赞/分享数, Base 内容域
 * 与商品域已分库, 该跨库 JOIN 运行期不可用。分页改由本 DAO 的 default getLw 方法纯条件重写,
 * 点赞/分享数走跨域降级(暂不填充)。详见 {@code VideoRepositoryImpl} TODO[cross-domain]。</p>
 *
 * @author KC
 */
@Mapper
@Repository
public interface VideoDAO extends BaseMapper<VideoDO> {

    /**
     * 构建视频查询条件
     *
     * <p>原 {@code getLwByPage}、{@code getLw(VideoQuery, Long)} 与 {@code getLwByUserIssue}
     * 的条件已并入 {@link VideoQuery}: 名称、显示状态、分类、发布人、发布人集合、主键集合、
     * 创建时间区间为空时不追加条件; {@code oneself} 为 false 时按
     * {@link VideoQuery#getAccountId()} 排除本人视频。</p>
     *
     * <p>随机排序与数量限制仍保留原有固定 SQL 修饰: 随机时 {@code ORDER BY RAND()}
     * (有 limit 时追加 {@code LIMIT n}); 非随机时按创建时间倒序(有 limit 时追加 {@code LIMIT n}),
     * 该 {@code last(...)} 修饰无法由 Query 条件字段等价表达, 故仍在本方法内按入参追加。</p>
     *
     * @param query 列表查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<VideoDO> getLw(VideoQuery query) {
        BaseLambdaQueryWrapper<VideoDO> wrapper = new BaseLambdaQueryWrapper<>(VideoDO.class);
        wrapper.notEmptyLike(VideoDO::getName, query.getName())
                .notEmptyEq(VideoDO::getIsVisible, query.getIsVisible())
                .notEmptyEq(VideoDO::getCategoryId, query.getCategoryId())
                .notEmptyEq(VideoDO::getIssuerId, query.getIssuerId())
                .notEmptyIn(VideoDO::getIssuerId, query.getIssuerIds())
                .notEmptyIn(VideoDO::getId, query.getIdList());
        wrapper.between(query.getCreateTimeL() != null && query.getCreateTimeR() != null,
                VideoDO::getCreateTime, query.getCreateTimeL(), query.getCreateTimeR());
        wrapper.ne(Boolean.FALSE.equals(query.getOneself()), VideoDO::getIssuerId, query.getAccountId());

        // 如果需要随机排序, 使用 ORDER BY RAND()
        if (Boolean.TRUE.equals(query.getRandom())) {
            wrapper.last("ORDER BY RAND()");
            // 如果指定了 limit, 则限制查询数量
            if (query.getLimit() != null && query.getLimit() > 0) {
                wrapper.last("ORDER BY RAND() LIMIT " + query.getLimit());
            }
        } else {
            wrapper.orderByDesc(VideoDO::getCreateTime);
            // 如果指定了 limit, 则限制查询数量
            if (query.getLimit() != null && query.getLimit() > 0) {
                wrapper.last("LIMIT " + query.getLimit());
            }
        }
        return wrapper;
    }
}
