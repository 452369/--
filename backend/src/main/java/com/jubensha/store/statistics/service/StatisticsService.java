package com.jubensha.store.statistics.service;

import com.jubensha.store.dm.vo.DmPerformanceVO;
import com.jubensha.store.statistics.entity.DailyStat;
import com.jubensha.store.statistics.vo.CategoryPieVO;
import com.jubensha.store.statistics.vo.HotScriptVO;
import com.jubensha.store.statistics.vo.OccupancyVO;
import com.jubensha.store.statistics.vo.OverviewVO;
import com.jubensha.store.statistics.vo.RepeatVO;
import com.jubensha.store.statistics.vo.TrendVO;
import java.time.LocalDate;
import java.util.List;

/**
 * StatisticsService 服务接口。
 */
public interface StatisticsService {

    OverviewVO overview();

    List<TrendVO> trend(String metric, LocalDate start, LocalDate end);

    List<OccupancyVO> occupancy(LocalDate start, LocalDate end, String groupBy);

    List<DmPerformanceVO> dmRanking(LocalDate start, LocalDate end, int limit);

    List<HotScriptVO> hotScripts(LocalDate start, LocalDate end, int limit);

    List<CategoryPieVO> categoryPie(LocalDate start, LocalDate end);

    RepeatVO repeat(LocalDate start, LocalDate end);

    DailyStat rebuild(LocalDate date);

    List<DailyStat> dailyStats(LocalDate from, LocalDate to);
}
