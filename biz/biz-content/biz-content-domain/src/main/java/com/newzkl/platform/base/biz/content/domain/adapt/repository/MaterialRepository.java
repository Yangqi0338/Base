package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;

import java.util.List;

/**
 * 素材持久化端口
 *
 * <p>读写一律以账号为条件, 不支持跨账号访问</p>
 *
 * @author Reach
 */
public interface MaterialRepository {

    /**
     * 保存素材
     *
     * @param material 待保存素材
     * @return 素材主键
     */
    Long save(MaterialDTO material);

    /**
     * 分页查询素材
     *
     * @param accountId 账号 ID
     * @param query     媒体类型与分页条件
     * @return 素材分页
     */
    Page<MaterialDTO> page(Long accountId, MaterialQuery query);

    /**
     * 统计账号素材条数
     *
     * <p>已逻辑删除的素材不计数, 删后额度自然释放</p>
     *
     * @param accountId 账号 ID
     * @return 素材条数
     */
    int countByAccount(Long accountId);

    /**
     * 统计账号下普通素材条数 (bizType 为空)
     *
     * <p>业务素材不计入素材库容量限额</p>
     *
     * @param accountId 账号 ID
     * @return 普通素材条数
     */
    int countOrdinaryByAccount(Long accountId);

    /**
     * 查账号下已存在的展示名
     *
     * <p>用于同账号重名时追加后缀</p>
     *
     * @param accountId 账号 ID
     * @return 展示名集合
     */
    List<String> listDisplayNames(Long accountId);

    /**
     * 查询同账号同业务类型已存在的素材地址
     *
     * @param accountId 账号 ID
     * @param bizType 业务类型，空值仅查普通素材
     * @param urls 待校验地址
     * @return 已存在地址
     */
    List<String> existsUrls(Long accountId, MaterialEnum.BizType bizType, List<String> urls);

    /**
     * 查询同业务类型的指定地址素材
     *
     * @param accountId 账号 ID
     * @param bizType 业务类型，空值仅查普通素材
     * @param url 素材地址
     * @return 素材，未命中返回 null
     */
    MaterialDTO findByUrl(Long accountId, MaterialEnum.BizType bizType, String url);

    /**
     * 锁定读取同业务类型的指定地址素材
     *
     * <p>并发复制唯一键冲突后使用当前读，避免事务快照看不到已提交素材</p>
     *
     * @param accountId 账号 ID
     * @param bizType 业务类型，空值仅查普通素材
     * @param url 素材地址
     * @return 素材，未命中返回 null
     */
    MaterialDTO findByUrlForUpdate(Long accountId, MaterialEnum.BizType bizType, String url);

    /**
     * 查账号下已登记 AI 素材的来源业务号
     *
     * <p>供他域判定某条生成任务是否已转入素材库</p>
     *
     * @param accountId     账号 ID
     * @param sourceBizNos  来源业务号(生成任务号)列表
     * @return 已登记的业务号集合, 去重
     */
    List<String> existsSourceBizNos(Long accountId, List<String> sourceBizNos);

    /**
     * 按素材业务号查素材
     *
     * @param accountId  账号 ID
     * @param materialNo 素材业务号
     * @return 素材, 不存在或非本账号素材返回 null
     */
    MaterialDTO findByNo(Long accountId, String materialNo);

    /**
     * 更新素材内容
     *
     * @param material 当前账号与素材号定位的内容，不修改归属、来源或媒体类型
     * @return 影响行数，0 表示不存在或非本账号素材
     */
    int updateContent(MaterialDTO material);

    /**
     * 按主键批量查素材
     *
     * @param accountId 账号 ID
     * @param idList    素材主键列表
     * @return 素材列表, 不存在或非本账号素材不返回
     */
    List<MaterialDTO> listByIds(Long accountId, List<Long> idList);

    /**
     * 锁定读取当前账号的素材
     *
     * <p>关联刚复用的并发素材时使用当前读，避免事务快照看不到已提交记录</p>
     *
     * @param accountId 账号 ID
     * @param idList 素材 ID 列表
     * @return 当前可见的本账号素材
     */
    List<MaterialDTO> listByIdsForUpdate(Long accountId, List<Long> idList);

    /**
     * 按主键批量查素材 (不限账号)
     *
     * <p>仅供已通过业务归属校验的关联回显使用, 入口查询仍须带账号</p>
     *
     * @param idList 素材主键列表
     * @return 素材列表
     */
    List<MaterialDTO> listByIds(List<Long> idList);

    /**
     * 按素材业务号批量查素材
     *
     * @param accountId   账号 ID
     * @param materialNos 素材业务号列表
     * @return 素材列表, 不存在或非本账号素材不返回
     */
    List<MaterialDTO> listByNos(Long accountId, List<String> materialNos);

    /**
     * 按素材业务号批量逻辑删除
     *
     * @param accountId   账号 ID
     * @param materialNos 素材业务号列表
     * @return 影响行数, 小于请求条数表示部分素材不存在或非本账号素材
     */
    int markDeleted(Long accountId, List<String> materialNos);
}
