package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SeatPackageDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.virtual.SeatPackageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.apache.ibatis.annotations.Mapper;

/**
 * 席位套餐表Mapper接口
 */
@Mapper
public interface SeatPackageDAO extends BaseMapper<SeatPackageDO> {

    /**
     * 构建席位套餐通用查询条件
     *
     * <p>分页与列表两个旧口径已并入本方法: 状态与搜索条件一致, 仅排序不同。
     * {@link SeatPackageQuery#getIdDesc()} 为 true 时按主键倒序(旧 {@code getLwByList} 口径),
     * 否则按旧 {@code getLw} 口径 —— 非平台身份按 {@code seat_num} 升序, 平台身份不排序。</p>
     *
     * @param req 查询入参
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<SeatPackageDO> getLw(SeatPackageQuery req) {
        BaseLambdaQueryWrapper<SeatPackageDO> wrapper = new BaseLambdaQueryWrapper<>(SeatPackageDO.class);
        wrapper.eq(req.getState() != null, SeatPackageDO::getState, req.getState());
        if (Boolean.TRUE.equals(req.getIdDesc())) {
            wrapper.orderByDesc(SeatPackageDO::getId);
        } else {
            wrapper.orderByAsc(AccountEnum.Identity.PLATFORM != req.getIdentity(), SeatPackageDO::getSeatNum);
        }
        if (StrUtil.isNotBlank(req.getSearchContent())) {
            wrapper.and(w -> w
                    .eq(SeatPackageDO::getSeatPackageCode, req.getSearchContent())
                    .or()
                    .like(SeatPackageDO::getSeatPackageName, req.getSearchContent())
            );
        }
        wrapper.orderBy(req);
        return wrapper;
    }
}
