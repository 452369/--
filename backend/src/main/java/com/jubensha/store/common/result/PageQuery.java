package com.jubensha.store.common.result;

import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 统一分页 + 排序入参。
 * <p>所有列表接口继承或组合该类，保证 page/size/sortBy/sortOrder 参数口径一致。</p>
 *
 * <p><b>排序字段安全策略</b>：前端传来的是「排序意图」，可能是 VO 属性名（如 createdAt / scriptName /
 * statusLabel），并不等于数据库列名。若直接拼进 SQL，MySQL 会抛 "Unknown column"，
 * 导致整个列表接口 500（表现为页面整片加载不出来）。因此这里统一做三件事：</p>
 * <ol>
 *   <li>驼峰转下划线（createdAt → created_at）；</li>
 *   <li>用 MyBatis-Plus 的实体表信息校验该列是否真实存在；</li>
 *   <li>校验不通过时**回退到默认排序列**，绝不产生非法 SQL。</li>
 * </ol>
 */
@Data
@Schema(name = "PageQuery", description = "统一分页查询参数")
public class PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 500;

    /** 实体 -> 真实列名集合 缓存，避免每次分页都反射一次 */
    private static final Map<Class<?>, Set<String>> COLUMN_CACHE = new ConcurrentHashMap<>();

    @Schema(description = "页码，从 1 开始", example = "1", defaultValue = "1")
    @Min(value = 1, message = "页码最小为 1")
    private Integer page = DEFAULT_PAGE;

    @Schema(description = "每页条数，最大 500（日历/排班矩阵类查询需要整周数据）", example = "10", defaultValue = "10")
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = MAX_SIZE, message = "每页条数最大为 500")
    private Integer size = DEFAULT_SIZE;

    @Schema(description = "排序字段，可用 VO 属性名（createdAt）或数据库列名（created_at）", example = "created_at")
    private String sortBy;

    @Schema(description = "排序方向 asc / desc", example = "desc", defaultValue = "desc")
    private String sortOrder = "desc";

    public long currentPage() {
        return page == null || page < 1 ? DEFAULT_PAGE : page;
    }

    public long pageSize() {
        if (size == null || size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    private boolean isAsc() {
        return "asc".equalsIgnoreCase(StringUtils.trimToEmpty(sortOrder));
    }

    /**
     * 构建 MyBatis-Plus 分页对象（推荐用法）。
     *
     * @param entityClass       当前查询对应的实体类，用于校验排序列是否真实存在
     * @param defaultSortColumn 默认排序列（必须是数据库真实列名）
     */
    public <T> Page<T> toPage(Class<?> entityClass, String defaultSortColumn) {
        Page<T> mpPage = new Page<>(currentPage(), pageSize());
        String column = resolveSortColumn(entityClass, sortBy, defaultSortColumn);
        if (StringUtils.isNotBlank(column)) {
            mpPage.addOrder(isAsc() ? OrderItem.asc(column) : OrderItem.desc(column));
        }
        return mpPage;
    }

    public <T> Page<T> toPage(Class<?> entityClass) {
        return toPage(entityClass, "created_at");
    }

    /**
     * 解析最终用于 ORDER BY 的列名。
     *
     * @return 合法列名；无法确认时返回默认列（默认列也非法时返回 null，即不排序）
     */
    private String resolveSortColumn(Class<?> entityClass, String requested, String defaultColumn) {
        Set<String> columns = entityClass == null ? Set.of()
                : COLUMN_CACHE.computeIfAbsent(entityClass, PageQuery::resolveColumns);
        String candidate = toSnakeCase(requested);
        if (candidate != null && columns.contains(candidate)) {
            return candidate;
        }
        String fallback = toSnakeCase(defaultColumn);
        if (fallback != null && (columns.isEmpty() || columns.contains(fallback))) {
            return fallback;
        }
        return null;
    }

    /** 驼峰/中划线统一转下划线，并做标识符安全校验（防 SQL 注入） */
    private String toSnakeCase(String column) {
        if (StringUtils.isBlank(column)) {
            return null;
        }
        String snake = column.trim()
                .replace('-', '_')
                .replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .toLowerCase();
        if (!snake.matches("[a-z0-9_]{1,64}")) {
            return null;
        }
        return snake;
    }

    /** 从 MyBatis-Plus 的实体表信息里取出全部真实列名 */
    private static Set<String> resolveColumns(Class<?> entityClass) {
        Set<String> columns = new HashSet<>();
        try {
            TableInfo tableInfo = TableInfoHelper.getTableInfo(entityClass);
            if (tableInfo == null) {
                return columns;
            }
            if (StringUtils.isNotBlank(tableInfo.getKeyColumn())) {
                columns.add(tableInfo.getKeyColumn());
            }
            tableInfo.getFieldList().forEach(field -> {
                if (StringUtils.isNotBlank(field.getColumn())) {
                    columns.add(field.getColumn());
                }
            });
        } catch (Exception ignored) {
            // 实体尚未被 MyBatis-Plus 初始化时返回空集合，调用方会自动回退到默认列
        }
        return columns;
    }
}
