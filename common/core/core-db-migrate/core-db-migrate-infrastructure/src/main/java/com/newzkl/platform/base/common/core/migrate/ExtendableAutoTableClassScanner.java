package com.newzkl.platform.base.common.core.migrate;

import org.dromara.autotable.core.utils.TableMetadataHandler;
import org.dromara.mpe.autotable.CustomAutoTableClassScanner;

import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 支持插件 DO 继承覆盖的 AutoTable 实体扫描器
 *
 * <p>插件可以继承 biz 的 DO 并映射到同一张表, 以追加插件独有的列; 未装配插件时表结构保持 biz 原样。
 * AutoTable 遇到同表多实体会直接抛错, 本扫描器在扫描结果中剔除被同表子类覆盖的祖先类,
 * 只把最下层的子类交给 AutoTable 建表, 子类会继承父类全部列。</p>
 *
 * <p>同一张表存在两个互不继承的实体时不做处理, 仍由 AutoTable 报重名错误, 避免静默合并两份定义。</p>
 *
 * @author KC
 */
public class ExtendableAutoTableClassScanner extends CustomAutoTableClassScanner {

    @Override
    public Set<Class<?>> scan(String[] basePackages) {
        return retainLeaves(super.scan(basePackages), TableMetadataHandler::getTableName);
    }

    /**
     * 剔除被同表子类覆盖的祖先实体
     *
     * @param classes   扫描得到的实体类
     * @param tableName 实体类到表名的解析规则
     * @return 每张表只保留最下层子类后的实体类集合
     */
    static Set<Class<?>> retainLeaves(Set<Class<?>> classes, Function<Class<?>, String> tableName) {
        return classes.stream()
                .filter(candidate -> classes.stream().noneMatch(other -> other != candidate
                        && candidate.isAssignableFrom(other)
                        && Objects.equals(tableName.apply(candidate), tableName.apply(other))))
                .collect(Collectors.toSet());
    }
}
