package com.jubensha.store.community.service.impl;

import com.jubensha.store.community.service.RankingService;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.jubensha.store.common.constant.RedisKeys;
import com.jubensha.store.common.util.JsonUtils;
import com.jubensha.store.community.vo.RankingItemVO;
import com.jubensha.store.dm.entity.DmProfile;
import com.jubensha.store.dm.mapper.DmProfileMapper;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.enums.ScriptStatus;
import com.jubensha.store.script.mapper.ScriptMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.jubensha.store.common.cache.KeyValueStore;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 榜单服务：高分剧本榜、热销剧本榜、高人气 DM 榜。
 *
 * <p>结果写入 Redis（60 秒），避免首页/榜单接口在高峰期反复扫全表。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RankingServiceImpl implements RankingService {

    private final ScriptMapper scriptMapper;
    private final DmProfileMapper dmProfileMapper;
    private final KeyValueStore keyValueStore;

    /** 剧本榜：SCORE 评分优先 / HEAT 热度 / SALES 销量 */
    public List<RankingItemVO> scriptRanking(String type, int limit) {
        String key = RedisKeys.ranking("script:" + type + ":" + limit);
        try {
            String cached = keyValueStore.get(key).orElse(null);
            if (cached != null && !cached.isBlank()) {
                List<RankingItemVO> list = JsonUtils.parse(cached,
                        new com.fasterxml.jackson.core.type.TypeReference<List<RankingItemVO>>() {
                        });
                if (list != null && !list.isEmpty()) {
                    return list;
                }
            }
        } catch (Exception e) {
            log.warn("读取榜单缓存失败: {}", e.getMessage());
        }
        List<Script> scripts = scriptMapper.selectList(Wrappers.<Script>lambdaQuery()
                .eq(Script::getStatus, ScriptStatus.ON_SHELF)
                .last("limit 100"));
        Comparator<Script> comparator = switch (type == null ? "SCORE" : type.toUpperCase()) {
            case "HEAT" -> Comparator.comparing((Script s) -> s.getHeat() == null ? 0 : s.getHeat()).reversed();
            case "SALES" -> Comparator.comparing((Script s) -> s.getPlayerCount() == null ? 0 : s.getPlayerCount())
                    .reversed();
            default -> Comparator.comparing((Script s) -> s.getRating() == null ? java.math.BigDecimal.ZERO : s.getRating())
                    .reversed()
                    .thenComparing(s -> s.getRatingCount() == null ? 0 : s.getRatingCount(), Comparator.reverseOrder());
        };
        List<RankingItemVO> result = new ArrayList<>();
        List<Script> sorted = scripts.stream().sorted(comparator).limit(Math.min(limit, 50)).toList();
        for (int i = 0; i < sorted.size(); i++) {
            Script script = sorted.get(i);
            RankingItemVO vo = new RankingItemVO();
            vo.setRank(i + 1);
            vo.setId(script.getId());
            vo.setName(script.getName());
            vo.setCover(script.getCover());
            vo.setSubtitle((script.getCategory() == null ? "" : script.getCategory().getLabel())
                    + " · " + script.getMinPlayers() + "-" + script.getMaxPlayers() + "人");
            vo.setScore(script.getRating());
            vo.setHeat(script.getHeat());
            vo.setSalesCount(script.getSalesCount());
            vo.setPlayerCount(script.getPlayerCount());
            result.add(vo);
        }
        cache(key, result);
        return result;
    }

    /** DM 人气榜 */
    public List<RankingItemVO> dmRanking(int limit) {
        String key = RedisKeys.ranking("dm:" + limit);
        try {
            String cached = keyValueStore.get(key).orElse(null);
            if (cached != null && !cached.isBlank()) {
                List<RankingItemVO> list = JsonUtils.parse(cached,
                        new com.fasterxml.jackson.core.type.TypeReference<List<RankingItemVO>>() {
                        });
                if (list != null && !list.isEmpty()) {
                    return list;
                }
            }
        } catch (Exception e) {
            log.warn("读取 DM 榜单缓存失败: {}", e.getMessage());
        }
        List<DmProfile> dms = dmProfileMapper.selectList(Wrappers.<DmProfile>lambdaQuery()
                .orderByDesc(DmProfile::getRating, DmProfile::getTotalSessions)
                .last("limit " + Math.min(limit, 50)));
        List<RankingItemVO> result = new ArrayList<>();
        for (int i = 0; i < dms.size(); i++) {
            DmProfile dm = dms.get(i);
            RankingItemVO vo = new RankingItemVO();
            vo.setRank(i + 1);
            vo.setId(dm.getId());
            vo.setName(dm.getStageName());
            vo.setAvatar(dm.getAvatar());
            vo.setSubtitle((dm.getLevel() == null ? "" : dm.getLevel().getLabel())
                    + " · 带本 " + (dm.getTotalSessions() == null ? 0 : dm.getTotalSessions()) + " 场");
            vo.setScore(dm.getRating());
            vo.setPlayerCount(dm.getTotalPlayers());
            vo.setExtra(dm.getGoodGenres());
            result.add(vo);
        }
        cache(key, result);
        return result;
    }

    private void cache(String key, List<RankingItemVO> result) {
        try {
            keyValueStore.set(key, JsonUtils.toJson(result), Duration.ofSeconds(60));
        } catch (Exception e) {
            log.warn("写入榜单缓存失败: {}", e.getMessage());
        }
    }
}
