package com.newzkl.platform.base.biz.goods.application.goods.service.spu.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuCategoryService;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.IndustryRepository;
import com.newzkl.platform.base.biz.goods.domain.brand.service.BrandDomain;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.assembler.CategoryAssembler;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.brand.BrandReq;
import com.newzkl.platform.base.biz.goods.model.goods.req.brand.IndustryReq;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.IndustryVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商品分类应用服务实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpuCategoryServiceImpl implements SpuCategoryService {

    /**
     * 缺口说明统一前缀
     */
    private static final String GAP = "TODO[capability-gap]: ";

    private final IndustryRepository industryRepository;
    private final SpuCategoryRepository spuCategoryRepository;
    private final SpuRepository spuRepository;
    private final CategoryAssembler categoryAssembler;
    private final BrandDomain brandDomain;

    /**
     * 按分类分组统计 SPU 数并回填 {@code spuNum}
     *
     * @param list 待回填的分类列表
     * @return 同一个 list 实例(已回填)
     */
    private List<SpuCategoryVO> fillSpuNum(List<SpuCategoryVO> list) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        List<Long> idList = list.stream().map(SpuCategoryVO::getId).filter(Objects::nonNull).toList();
        Map<Long, Integer> numMap = spuRepository.countSpuByCategory(idList).stream()
                .filter(item -> item.getId() != null)
                .collect(Collectors.toMap(SpuCategoryVO::getId, SpuCategoryVO::getSpuNum, (a, b) -> a));
        list.forEach(item -> item.setSpuNum(numMap.get(item.getId())));
        return list;
    }

    /**
     * 分类绑定/解绑行业
     *
     * <p>行业侧以逗号串保存已绑定的分类 ID 集合, 绑定即追加, 解绑即剔除。</p>
     *
     * @param industryId 行业主键
     * @param categoryId 分类主键
     * @param bind       true 绑定, false 解绑
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindIndustry(Long industryId, Long categoryId, boolean bind) {
        IndustryVO industry = industryRepository.industry(industryId);
        String newIdList = bind
                ? BizUtil.addIdString(industry.getCategoryIdList(), categoryId)
                : BizUtil.cutIdString(industry.getCategoryIdList(), categoryId);
        IndustryReq industryReq = categoryAssembler.vo2Req(industry);
        industryReq.setCategoryIdList(newIdList);
        industryRepository.industryEdit(industryReq);
        log.info("[goods][category] 分类绑定行业完成 industryId={} categoryId={} bind={}",
                industryId, categoryId, bind);
    }

    /**
     * 分类绑定/解绑品牌
     *
     * <p>品牌侧 {@code category_id_list} 为唯一真源: 读品牌现有分类集合, 绑定即追加,
     * 解绑即剔除, 再走 {@link BrandDomain#brandSave} 整存整取; 分类本身不再存品牌。</p>
     *
     * @param categoryId 分类主键
     * @param brandId    品牌主键
     * @param isBind     true 绑定, false 解绑
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindBrand(Long categoryId, Long brandId, boolean isBind) {
        ThrowsException.isTrue(spuCategoryRepository.category(categoryId) == null,
                BaseErrorCode.NODATA, "分类");
        BrandDTO brand = brandDomain.brandById(brandId);
        ThrowsException.isTrue(brand == null, BaseErrorCode.NODATA, "品牌");

        List<Long> categoryIdList = new ArrayList<>();
        if (CollUtil.isNotEmpty(brand.getCategoryIdList())) {
            categoryIdList.addAll(brand.getCategoryIdList());
        }
        if (isBind) {
            if (!categoryIdList.contains(categoryId)) {
                categoryIdList.add(categoryId);
            }
        } else {
            categoryIdList.remove(categoryId);
        }

        BrandReq brandReq = new BrandReq();
        brandReq.setId(brandId);
        brandReq.setCategoryIdList(categoryIdList);
        brandDomain.brandSave(brandReq);
        log.info("[goods][category] 分类绑定品牌完成 categoryId={} brandId={} bind={}",
                categoryId, brandId, isBind);
    }

    /**
     * 分类列表
     *
     * <p>供应商角色下当前不做所属行业过滤 (跨域取供应商行业列表能力缺失)。</p>
     *
     * @param categoryQuery 分类查询条件
     * @return 分类列表
     */
    @Override
    public List<SpuCategoryVO> categoryList(SpuCategoryQuery categoryQuery) {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (AccountEnum.Identity.SUPPLIER == identity) {
            log.warn(GAP + "供应商分类列表未按所属行业过滤, 缺 user 域 supplierFacade 取行业列表能力");
        }
        return fillSpuNum(spuCategoryRepository.categoryList(categoryQuery));
    }

    /**
     * app 市场分类列表
     *
     * <p>等价于平台归属 (accountId = 0) 的 {@link SpuCategoryServiceImpl#categoryList}。</p>
     *
     * @param categoryQuery 分类查询条件
     * @return 分类列表
     */
    @Override
    public List<SpuCategoryVO> appCategoryList(SpuCategoryQuery categoryQuery) {
        categoryQuery.setAccountId(0L);
        return fillSpuNum(spuCategoryRepository.categoryList(categoryQuery));
    }
}
