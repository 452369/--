package com.jubensha.store.community.controller;

import com.jubensha.store.common.result.Result;
import com.jubensha.store.community.service.RankingService;
import com.jubensha.store.community.vo.RankingItemVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 榜单接口（公开，带 60 秒 Redis 缓存）。
 */
@Tag(name = "榜单推荐", description = "高分剧本榜、热销剧本榜、高人气 DM 榜")
@RestController
@RequestMapping("/api/v1/rankings")
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    @Operation(summary = "剧本榜", description = "type=SCORE(高分)/HEAT(人气)/SALES(热销)")
    @GetMapping("/scripts")
    public Result<List<RankingItemVO>> scripts(@RequestParam(defaultValue = "SCORE") String type,
                                               @RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(rankingService.scriptRanking(type, limit));
    }

    @Operation(summary = "DM 人气榜")
    @GetMapping("/dms")
    public Result<List<RankingItemVO>> dms(@RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(rankingService.dmRanking(limit));
    }
}
