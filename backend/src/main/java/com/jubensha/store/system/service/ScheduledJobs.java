package com.jubensha.store.system.service;

import com.jubensha.store.group.service.GroupService;
import com.jubensha.store.order.service.OrderService;
import com.jubensha.store.statistics.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 定时任务：订单超时关闭、拼局到期处理、统计快照生成。
 *
 * <p>生产环境应改为分布式调度（如 XXL-JOB）或加分布式锁避免多实例重复执行；
 * 本项目为单体部署，直接使用 Spring Scheduling。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledJobs {

    private final OrderService orderService;
    private final GroupService groupService;
    private final StatisticsService statisticsService;

    /** 每分钟：关闭超时未支付订单 */
    @Scheduled(fixedDelay = 60_000, initialDelay = 20_000)
    public void closeTimeoutOrders() {
        try {
            int count = orderService.expireTimeoutOrders();
            if (count > 0) {
                log.info("[定时任务] 关闭超时订单 {} 笔", count);
            }
        } catch (Exception e) {
            log.error("[定时任务] 关闭超时订单异常", e);
        }
    }

    /** 每 5 分钟：处理到期未成团的拼局 */
    @Scheduled(fixedDelay = 300_000, initialDelay = 30_000)
    public void handleExpiredGroups() {
        try {
            int count = groupService.dissolveExpiredGroups();
            if (count > 0) {
                log.info("[定时任务] 处理到期拼局 {} 个", count);
            }
        } catch (Exception e) {
            log.error("[定时任务] 处理到期拼局异常", e);
        }
    }

    /** 每日 01:10：重建昨日经营统计快照 */
    @Scheduled(cron = "0 10 1 * * ?")
    public void rebuildDailyStat() {
        try {
            statisticsService.rebuild(LocalDate.now().minusDays(1));
        } catch (Exception e) {
            log.error("[定时任务] 重建统计快照异常", e);
        }
    }
}
