package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.ReportDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.report.ReportQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 报告DAO
 *
 * @author kc
 */
@Mapper
public interface ReportDAO extends BaseMapper<ReportDO> {

    /**
     * 构建报告通用查询条件
     *
     * <p>categoryId/spuId 打 report 表冗余逗号拼接列 (末字符恒为 ',', 如 '1,11,2,'),
     * 按 "{id}," 右模糊匹配</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<ReportDO> getLw(ReportQuery query) {
        BaseLambdaQueryWrapper<ReportDO> wrapper = new BaseLambdaQueryWrapper<>(ReportDO.class)
                .notEmptyLike(ReportDO::getName, query.getName())
                .notEmptyIn(ReportDO::getId, query.getIdList())
                .notEmptyLikeRight(ReportDO::getCategoryIdList, idComma(query.getCategoryId()))
                .notEmptyLikeRight(ReportDO::getSpuIdList, idComma(query.getSpuId()));
        // ge/lt 自类型定死为 LambdaQueryWrapper, 断链语句式调用
        wrapper.ge(StrUtil.isNotBlank(query.getCreateStartTime()), ReportDO::getCreateTime, query.getCreateStartTime());
        wrapper.lt(StrUtil.isNotBlank(query.getCreateEndTime()), ReportDO::getCreateTime, query.getCreateEndTime());
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * ID 转逗号右模糊前缀
     *
     * @param id 分类/商品 ID
     * @return "{id},", 入参为 null 返回 null
     */
    private static String idComma(Long id) {
        return id == null ? null : id + ",";
    }
}
