package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.entity.SeatPackageDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.virtual.SeatPackageQuery;
import com.newzkl.platform.base.biz.goods.domain.virtual.repository.SeatPackageRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SeatPackageDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SeatPackageDO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 席位套餐仓储实现
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class SeatPackageRepositoryImpl extends RepositorySupport implements SeatPackageRepository {

    private final SeatPackageDAO seatPackageDAO;

    @Override
    public void create(SeatPackageDTO seatPackageDTO) {
        SeatPackageDO seatPackageDO = TransferUtils.transfer(seatPackageDTO, SeatPackageDO::new);
        seatPackageDAO.insert(seatPackageDO);
    }

    @Override
    public void update(SeatPackageDTO seatPackageDTO) {
        SeatPackageDO seatPackageDO = TransferUtils.transfer(seatPackageDTO, SeatPackageDO::new);
        seatPackageDAO.updateById(seatPackageDO);
    }

    @Override
    public SeatPackageDTO detail(Long id) {
        SeatPackageDO entity = seatPackageDAO.selectById(id);
        return TransferUtils.transfer(entity, SeatPackageDTO.class);
    }

    @Override
    public Page<SeatPackageDTO> seatPackagePage(SeatPackageQuery req) {
        // 执行分页查询
        Page<SeatPackageDO> page = seatPackageDAO.selectPage(RepositorySupport.page(req), seatPackageDAO.getLw(req));
        return TransferUtils.transferPage(page, SeatPackageDTO.class);
    }

    @Override
    public List<SeatPackageDTO> seatPackageList(SeatPackageQuery req) {
        // 列表口径: 只取状态/搜索条件, 排序按主键倒序
        SeatPackageQuery query = new SeatPackageQuery();
        query.setState(req.getState());
        query.setSearchContent(req.getSearchContent());
        query.setIdDesc(Boolean.TRUE);

        // 执行列表查询
        List<SeatPackageDO> list = seatPackageDAO.selectList(seatPackageDAO.getLw(query));

        // 转换为响应对象列表
        return TransferUtils.transfers(list, SeatPackageDTO.class);
    }
}
