package com.jubensha.store.script.service.impl;

import com.jubensha.store.script.service.ScriptService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jubensha.store.common.enums.ErrorCode;
import com.jubensha.store.common.exception.BizException;
import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.script.dto.ScriptQueryDTO;
import com.jubensha.store.script.dto.ScriptRecordDTO;
import com.jubensha.store.script.dto.ScriptSaveDTO;
import com.jubensha.store.script.dto.ScriptStatusDTO;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.entity.ScriptStatusRecord;
import com.jubensha.store.script.enums.ScriptCategory;
import com.jubensha.store.script.enums.ScriptRecordType;
import com.jubensha.store.script.enums.ScriptStatus;
import com.jubensha.store.script.mapper.ScriptMapper;
import com.jubensha.store.script.mapper.ScriptStatusRecordMapper;
import com.jubensha.store.script.vo.ScriptDetailVO;
import com.jubensha.store.script.vo.ScriptRecordVO;
import com.jubensha.store.script.vo.ScriptVO;
import com.jubensha.store.common.util.JsonUtils;
import com.jubensha.store.user.entity.SysUser;
import com.jubensha.store.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.jubensha.store.common.cache.KeyValueStore;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 剧本库服务：剧本维护、上架下架、筛选搜索、损坏维修登记。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScriptServiceImpl implements ScriptService {

    private static final String HOT_CACHE_KEY = "jbs:cache:script:hot";

    private final ScriptMapper scriptMapper;
    private final ScriptStatusRecordMapper recordMapper;
    private final SysUserMapper sysUserMapper;
    private final KeyValueStore keyValueStore;
    private final com.jubensha.store.system.service.SystemConfigService configService;

    public PageResult<ScriptVO> page(ScriptQueryDTO query) {
        LambdaQueryWrapper<Script> wrapper = Wrappers.<Script>lambdaQuery()
                .eq(query.getStatus() != null && !query.getStatus().isBlank(), Script::getStatus,
                        parseStatus(query.getStatus()))
                .eq(query.getCategory() != null && !query.getCategory().isBlank(), Script::getCategory,
                        parseCategory(query.getCategory()))
                .eq(query.getDifficulty() != null, Script::getDifficulty, query.getDifficulty())
                .ge(query.getMinPlayers() != null, Script::getMinPlayers, query.getMinPlayers())
                // 可玩人数：N 落在 [min_players, max_players] 区间内的剧本
                .le(query.getPlayers() != null, Script::getMinPlayers, query.getPlayers())
                .ge(query.getPlayers() != null, Script::getMaxPlayers, query.getPlayers())
                .ge(query.getMinPrice() != null, Script::getPrice, query.getMinPrice())
                .le(query.getMaxPrice() != null, Script::getPrice, query.getMaxPrice())
                .eq(query.getRecommended() != null, Script::getRecommended, query.getRecommended());
        if (query.getBookable() == null || Boolean.TRUE.equals(query.getBookable())) {
            wrapper.eq(Script::getStatus, ScriptStatus.ON_SHELF);
        }
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            String kw = query.getKeyword();
            wrapper.and(w -> w.like(Script::getName, kw)
                    .or().like(Script::getTags, kw)
                    .or().like(Script::getAuthor, kw)
                    .or().like(Script::getPublisher, kw)
                    .or().like(Script::getIntro, kw));
        }
        // 排序白名单：允许 heat/sales_count/rating/price/created_at
        String sortBy = query.getSortBy();
        if (sortBy == null || sortBy.isBlank()) {
            wrapper.orderByDesc(Script::getRecommended, Script::getHeat);
        }
        // 未显式排序时让 wrapper 的「推荐位 > 热度」生效，避免被分页默认排序顶掉
        Page<Script> page = (sortBy == null || sortBy.isBlank())
                ? new Page<>(query.currentPage(), query.pageSize())
                : query.toPage(Script.class, "heat");
        page = scriptMapper.selectPage(page, wrapper);
        return PageResult.of(page, this::toVo);
    }

    public ScriptDetailVO detail(Long id) {
        Script script = require(id);
        ScriptDetailVO vo = new ScriptDetailVO();
        copyBase(script, vo);
        vo.setImages(JsonUtils.parseStringList(script.getImages()));
        vo.setAuthor(script.getAuthor());
        vo.setPublisher(script.getPublisher());
        vo.setIntro(script.getIntro());
        vo.setBackground(script.getBackground());
        vo.setPublishAt(script.getPublishAt());
        vo.setRecords(records(id));
        // 退款规则透出给玩家端：在剧本详情提前告知违约金口径
        vo.setCancelFreeHours(configService.getInt("order.cancel.free.hours", 24));
        vo.setCancelFeeRate(configService.getDecimal("order.cancel.fee.rate", new java.math.BigDecimal("0.30")));
        return vo;
    }

    /** 首页推荐：推荐位优先，其次热度（30 秒 Redis 缓存） */
    public List<ScriptVO> recommend(int limit) {
        try {
            String cached = keyValueStore.get(HOT_CACHE_KEY).orElse(null);
            if (cached != null && !cached.isBlank()) {
                List<ScriptVO> list = JsonUtils.parse(cached, new TypeReference<List<ScriptVO>>() {
                });
                if (list != null && !list.isEmpty()) {
                    return list.size() > limit ? list.subList(0, limit) : list;
                }
            }
        } catch (Exception e) {
            log.warn("读取热门剧本缓存失败: {}", e.getMessage());
        }
        List<ScriptVO> result = scriptMapper.selectList(Wrappers.<Script>lambdaQuery()
                        .eq(Script::getStatus, ScriptStatus.ON_SHELF)
                        .orderByDesc(Script::getRecommended, Script::getHeat)
                        .last("limit " + Math.min(limit, 50))).stream()
                .map(this::toVo).toList();
        try {
            keyValueStore.delete(HOT_CACHE_KEY);
            if (!result.isEmpty()) {
                keyValueStore.set(HOT_CACHE_KEY, JsonUtils.toJson(result), java.time.Duration.ofSeconds(30));
            }
        } catch (Exception e) {
            log.warn("写入热门剧本缓存失败: {}", e.getMessage());
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(ScriptSaveDTO dto) {
        validateRange(dto);
        Long exists = scriptMapper.selectCount(Wrappers.<Script>lambdaQuery().eq(Script::getCode, dto.getCode()));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "剧本编号已存在");
        }
        Script script = new Script();
        applyDto(script, dto);
        script.setHeat(0);
        script.setRating(BigDecimal.ZERO);
        script.setRatingCount(0);
        script.setSalesCount(0);
        script.setPlayerCount(0);
        if (script.getStatus() == ScriptStatus.ON_SHELF) {
            script.setPublishAt(LocalDateTime.now());
        }
        scriptMapper.insert(script);
        evictHotCache();
        return script.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ScriptSaveDTO dto) {
        validateRange(dto);
        Script script = require(id);
        ScriptStatus before = script.getStatus();
        applyDto(script, dto);
        if (before != ScriptStatus.ON_SHELF && script.getStatus() == ScriptStatus.ON_SHELF) {
            script.setPublishAt(LocalDateTime.now());
        }
        scriptMapper.updateById(script);
        evictHotCache();
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        scriptMapper.deleteById(id);
        evictHotCache();
    }

    /** 上架 / 下架 / 转维修，并写入状态记录 */
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, ScriptStatusDTO dto, Long operatorId) {
        Script script = require(id);
        ScriptStatus target;
        try {
            target = ScriptStatus.valueOf(dto.getStatus().trim().toUpperCase());
        } catch (Exception e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的剧本状态: " + dto.getStatus());
        }
        if (target == ScriptStatus.ON_SHELF && (script.getStock() == null || script.getStock() <= 0)) {
            throw new BizException(ErrorCode.SCRIPT_STOCK_NOT_ENOUGH);
        }
        ScriptStatus before = script.getStatus();
        script.setStatus(target);
        if (target == ScriptStatus.ON_SHELF) {
            script.setPublishAt(LocalDateTime.now());
        }
        scriptMapper.updateById(script);

        ScriptStatusRecord record = new ScriptStatusRecord();
        record.setScriptId(id);
        record.setRecordType(target == ScriptStatus.ON_SHELF ? ScriptRecordType.PUBLISH
                : (target == ScriptStatus.MAINTAINING ? ScriptRecordType.DAMAGE : ScriptRecordType.UNPUBLISH));
        record.setBeforeStatus(before == null ? null : before.getCode());
        record.setAfterStatus(target.getCode());
        record.setQuantity(1);
        record.setDescription(dto.getReason() == null ? target.getLabel() : dto.getReason());
        record.setHandlerId(operatorId);
        recordMapper.insert(record);
        evictHotCache();
    }

    public List<ScriptRecordVO> records(Long scriptId) {
        List<ScriptStatusRecord> records = recordMapper.selectList(Wrappers.<ScriptStatusRecord>lambdaQuery()
                .eq(ScriptStatusRecord::getScriptId, scriptId)
                .orderByDesc(ScriptStatusRecord::getId));
        Map<Long, String> handlers = records.isEmpty() ? Map.of()
                : sysUserMapper.selectBatchIds(records.stream()
                        .map(ScriptStatusRecord::getHandlerId).filter(java.util.Objects::nonNull)
                        .distinct().toList()).stream()
                .collect(Collectors.toMap(SysUser::getId, SysUser::getNickname, (a, b) -> a));
        return records.stream().map(record -> {
            ScriptRecordVO vo = new ScriptRecordVO();
            vo.setId(record.getId());
            vo.setScriptId(record.getScriptId());
            vo.setRecordType(record.getRecordType() == null ? null : record.getRecordType().getCode());
            vo.setRecordTypeLabel(record.getRecordType() == null ? null : record.getRecordType().getLabel());
            vo.setBeforeStatus(record.getBeforeStatus());
            vo.setAfterStatus(record.getAfterStatus());
            vo.setDamageLevel(record.getDamageLevel());
            vo.setQuantity(record.getQuantity());
            vo.setCost(record.getCost());
            vo.setDescription(record.getDescription());
            vo.setImages(JsonUtils.parseStringList(record.getImages()));
            vo.setHandlerName(handlers.get(record.getHandlerId()));
            vo.setCreatedAt(record.getCreatedAt());
            return vo;
        }).toList();
    }

    /** 损坏 / 维修登记 */
    @Transactional(rollbackFor = Exception.class)
    public Long addRecord(Long scriptId, ScriptRecordDTO dto, Long operatorId) {
        Script script = require(scriptId);
        ScriptRecordType type;
        try {
            type = ScriptRecordType.valueOf(dto.getRecordType().trim().toUpperCase());
        } catch (Exception e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的记录类型: " + dto.getRecordType());
        }
        ScriptStatusRecord record = new ScriptStatusRecord();
        record.setScriptId(scriptId);
        record.setRecordType(type);
        record.setBeforeStatus(script.getStatus() == null ? null : script.getStatus().getCode());
        record.setDamageLevel(dto.getDamageLevel());
        record.setQuantity(dto.getQuantity() == null ? 1 : dto.getQuantity());
        record.setCost(dto.getCost());
        record.setDescription(dto.getDescription());
        record.setImages(dto.getImages() == null ? null : String.join(",", dto.getImages()));
        record.setHandlerId(operatorId);

        if (type == ScriptRecordType.DAMAGE) {
            int quantity = record.getQuantity();
            int stock = script.getStock() == null ? 0 : script.getStock();
            script.setStock(Math.max(stock - quantity, 0));
            // 严重损坏且无库存时自动转维修中，避免继续被预约
            if (record.getDamageLevel() != null && record.getDamageLevel() >= 3 && script.getStock() <= 0) {
                script.setStatus(ScriptStatus.MAINTAINING);
                record.setAfterStatus(ScriptStatus.MAINTAINING.getCode());
            } else {
                record.setAfterStatus(script.getStatus() == null ? null : script.getStatus().getCode());
            }
            scriptMapper.updateById(script);
            evictHotCache();
        } else if (type == ScriptRecordType.REPAIR) {
            script.setStock((script.getStock() == null ? 0 : script.getStock()) + record.getQuantity());
            if (script.getStatus() == ScriptStatus.MAINTAINING && script.getStock() > 0) {
                script.setStatus(ScriptStatus.ON_SHELF);
            }
            record.setAfterStatus(script.getStatus() == null ? null : script.getStatus().getCode());
            scriptMapper.updateById(script);
            evictHotCache();
        }
        recordMapper.insert(record);
        return record.getId();
    }

    /** 字典：题材 / 难度 / 状态，供前端渲染筛选器 */
    public Map<String, Object> dict() {
        Map<String, Object> dict = new LinkedHashMap<>();
        List<Map<String, String>> categories = new ArrayList<>();
        for (ScriptCategory category : ScriptCategory.values()) {
            categories.add(Map.of("code", category.getCode(), "label", category.getLabel()));
        }
        List<Map<String, String>> statuses = new ArrayList<>();
        for (ScriptStatus status : ScriptStatus.values()) {
            statuses.add(Map.of("code", status.getCode(), "label", status.getLabel()));
        }
        dict.put("categories", categories);
        dict.put("statuses", statuses);
        dict.put("difficulties", List.of(
                Map.of("code", "1", "label", "入门"),
                Map.of("code", "2", "label", "轻松"),
                Map.of("code", "3", "label", "进阶"),
                Map.of("code", "4", "label", "硬核"),
                Map.of("code", "5", "label", "地狱")));
        return dict;
    }

    public Script require(Long id) {
        Script script = scriptMapper.selectById(id);
        if (script == null) {
            throw new BizException(ErrorCode.SCRIPT_NOT_FOUND);
        }
        return script;
    }

    /** 校验剧本可预约（拼局/下单前置校验） */
    public Script requireBookable(Long id) {
        Script script = require(id);
        if (script.getStatus() == null || !script.getStatus().bookable()) {
            throw new BizException(ErrorCode.SCRIPT_NOT_ON_SHELF,
                    "《" + script.getName() + "》当前状态为「" + script.getStatus().getLabel() + "」，暂不可预约");
        }
        if (script.getStock() == null || script.getStock() <= 0) {
            throw new BizException(ErrorCode.SCRIPT_STOCK_NOT_ENOUGH);
        }
        return script;
    }

    /** 场次结束后回写销量与玩家数 */
    @Transactional(rollbackFor = Exception.class)
    public void increaseSales(Long scriptId, int players, BigDecimal revenue) {
        Script script = scriptMapper.selectById(scriptId);
        if (script == null) {
            return;
        }
        script.setSalesCount((script.getSalesCount() == null ? 0 : script.getSalesCount()) + 1);
        script.setPlayerCount((script.getPlayerCount() == null ? 0 : script.getPlayerCount()) + players);
        script.setHeat((script.getHeat() == null ? 0 : script.getHeat()) + players);
        scriptMapper.updateById(script);
        evictHotCache();
    }

    /** 评价后重算剧本评分 */
    @Transactional(rollbackFor = Exception.class)
    public void refreshRating(Long scriptId, BigDecimal avgScore, int ratingCount) {
        Script script = scriptMapper.selectById(scriptId);
        if (script == null) {
            return;
        }
        script.setRating(avgScore);
        script.setRatingCount(ratingCount);
        scriptMapper.updateById(script);
    }

    private void validateRange(ScriptSaveDTO dto) {
        if (dto.getMinPlayers() != null && dto.getMaxPlayers() != null
                && dto.getMinPlayers() > dto.getMaxPlayers()) {
            throw new BizException(ErrorCode.SCRIPT_PLAYER_RANGE_ILLEGAL, "最少人数不能大于最多人数");
        }
    }

    private void applyDto(Script script, ScriptSaveDTO dto) {
        script.setCode(dto.getCode());
        script.setName(dto.getName());
        script.setCategory(parseCategory(dto.getCategory()));
        script.setDifficulty(dto.getDifficulty());
        script.setMinPlayers(dto.getMinPlayers());
        script.setMaxPlayers(dto.getMaxPlayers());
        script.setDurationMinutes(dto.getDurationMinutes());
        script.setPrice(dto.getPrice());
        script.setOriginalPrice(dto.getOriginalPrice());
        script.setCover(dto.getCover());
        script.setImages(dto.getImages() == null ? null : String.join(",", dto.getImages()));
        script.setTags(dto.getTags() == null ? null : String.join(",", dto.getTags()));
        script.setAuthor(dto.getAuthor());
        script.setPublisher(dto.getPublisher());
        script.setIntro(dto.getIntro());
        script.setBackground(dto.getBackground());
        script.setStock(dto.getStock() == null ? 1 : dto.getStock());
        script.setRecommended(dto.getRecommended() == null ? 0 : dto.getRecommended());
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            script.setStatus(parseStatus(dto.getStatus()));
        } else if (script.getStatus() == null) {
            script.setStatus(ScriptStatus.DRAFT);
        }
    }

    /**
     * 解析题材。
     * <p>注意：本方法会被用作 {@code .eq(condition, column, parseCategory(x))} 的取值表达式，
     * 而 MyBatis-Plus 会**先求值再判断 condition**，因此空值必须返回 null 而不是抛异常。</p>
     */
    private ScriptCategory parseCategory(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        ScriptCategory category = ScriptCategory.of(code);
        if (category == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的剧本题材: " + code);
        }
        return category;
    }

    /** 解析状态；空值返回 null（原因同 {@link #parseCategory(String)}） */
    private ScriptStatus parseStatus(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        try {
            return ScriptStatus.valueOf(code.trim().toUpperCase());
        } catch (Exception e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "非法的剧本状态: " + code);
        }
    }

    private void evictHotCache() {
        try {
            keyValueStore.delete(HOT_CACHE_KEY);
        } catch (Exception ignored) {
        }
    }

    private ScriptVO toVo(Script script) {
        ScriptVO vo = new ScriptVO();
        copyBase(script, vo);
        return vo;
    }

    private void copyBase(Script script, ScriptVO vo) {
        vo.setId(script.getId());
        vo.setCode(script.getCode());
        vo.setName(script.getName());
        vo.setCategory(script.getCategory() == null ? null : script.getCategory().getCode());
        vo.setCategoryLabel(script.getCategory() == null ? null : script.getCategory().getLabel());
        vo.setDifficulty(script.getDifficulty());
        vo.setMinPlayers(script.getMinPlayers());
        vo.setMaxPlayers(script.getMaxPlayers());
        vo.setDurationMinutes(script.getDurationMinutes());
        vo.setPrice(script.getPrice());
        vo.setOriginalPrice(script.getOriginalPrice());
        vo.setCover(script.getCover());
        vo.setTags(JsonUtils.parseStringList(script.getTags()));
        vo.setStatus(script.getStatus() == null ? null : script.getStatus().getCode());
        vo.setStatusLabel(script.getStatus() == null ? null : script.getStatus().getLabel());
        vo.setStock(script.getStock());
        vo.setHeat(script.getHeat());
        vo.setRating(script.getRating());
        vo.setRatingCount(script.getRatingCount());
        vo.setSalesCount(script.getSalesCount());
        vo.setPlayerCount(script.getPlayerCount());
        vo.setRecommended(script.getRecommended());
        vo.setPublisher(script.getPublisher());
    }
}
