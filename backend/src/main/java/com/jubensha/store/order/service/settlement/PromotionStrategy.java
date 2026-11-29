package com.jubensha.store.order.service.settlement;

/**
 * 优惠策略（策略模式）。
 *
 * <p>新增一种优惠只需实现该接口并注册为 Spring Bean，结算引擎按 {@link #order()} 顺序串行执行，
 * 不需要修改引擎代码（开闭原则）。</p>
 */
public interface PromotionStrategy {

    /** 策略名称，用于结算明细展示 */
    String name();

    /** 执行顺序，值越小越先执行 */
    int order();

    /**
     * 对上下文施加优惠。实现应保证幂等：同一次结算中可能被调用多次的场景不存在，
     * 但重复调用不得产生累加副作用。
     */
    void apply(SettlementContext context);
}
