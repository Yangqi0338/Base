package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.VideoDO;
import com.newzkl.platform.base.biz.content.model.query.VideoQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 视频 DAO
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
     * (有 limit 时追加 {@code LIMIT n}), 此时不追加 Query 排序; 非随机时由
     * {@code orderBy(query)} 施加排序(未显式指定则默认 id 倒序), 有 limit 时追加 {@code LIMIT n}。</p>
     *
     * @param query 列表查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<VideoDO> getLw(VideoQuery query) {
        BaseLambdaQueryWrapper<VideoDO> wrapper = new BaseLambdaQueryWrapper<>(VideoDO.class);
        wrapper.notEmptyLike(VideoDO::getName, query.getName())
                .notEmptyEq(VideoDO::getIsVisible, query.getIsVisible())
                .notEmptyEq(VideoDO::getCategoryId, query.getCategoryId())
                .notEmptyIn(VideoDO::getIssuerId, query.getIssuerIds())
                .notEmptyIn(VideoDO::getId, query.getIdList())
                .notEmptyEq(VideoDO::getGoodsId, query.getGoodsId())
                .notEmptyEq(VideoDO::getMaterialId, query.getMaterialId())
                .notEmptyEq(VideoDO::getSpuId, query.getSpuId())
                .notEmptyEq(VideoDO::getType, query.getType())
                .notEmptyEq(VideoDO::getState, query.getState())
        ;
        wrapper.between(VideoDO::getCreateTime, query.getCreateTime());
        wrapper.ne(Boolean.FALSE.equals(query.getOneself()), VideoDO::getIssuerId, query.getAccountId());

        // 随机排序时 ORDER BY RAND() 独占排序, 不能再追加 Query 排序
        if (Boolean.TRUE.equals(query.getRandom())) {
            wrapper.last(query.getLimit() != null && query.getLimit() > 0
                    ? "ORDER BY RAND() LIMIT " + query.getLimit()
                    : "ORDER BY RAND()");
        } else {
            wrapper.orderBy(query);
            if (query.getLimit() != null && query.getLimit() > 0) {
                wrapper.last("LIMIT " + query.getLimit());
            }
        }
        return wrapper;
    }
}
