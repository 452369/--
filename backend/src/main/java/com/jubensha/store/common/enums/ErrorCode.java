package com.jubensha.store.common.enums;

import lombok.Getter;

/**
 * 全局错误码。
 * <p>编码规则：</p>
 * <ul>
 *   <li>0：成功</li>
 *   <li>4xxxx / 5xxxx（5 位通用）：参数、认证、权限、系统级错误</li>
 *   <li>1xxxx ~ 9xxxx（首位为模块号）：业务错误，便于前端按模块做差异化处理</li>
 * </ul>
 */
@Getter
public enum ErrorCode {

    // ==================== 通用 ====================
    SUCCESS(0, "success"),
    PARAM_INVALID(40000, "参数校验失败"),
    PARAM_ERROR(40001, "请求参数错误"),
    NOT_FOUND(40400, "请求的资源不存在"),
    METHOD_NOT_ALLOWED(40500, "请求方法不支持"),
    TOO_MANY_REQUESTS(42900, "请求过于频繁，请稍后再试"),
    SYSTEM_ERROR(50000, "系统繁忙，请稍后重试"),

    // ==================== 认证 / 权限 ====================
    UNAUTHORIZED(40100, "未登录或登录状态无效"),
    TOKEN_EXPIRED(40101, "登录已过期，请重新登录"),
    TOKEN_INVALID(40102, "身份凭证无效"),
    FORBIDDEN(40300, "无权限访问该资源"),

    // ==================== 1xxxx 认证与用户 ====================
    LOGIN_FAILED(10001, "用户名或密码错误"),
    ACCOUNT_DISABLED(10002, "账号已被禁用，请联系门店管理员"),
    USERNAME_EXISTS(10003, "用户名已被占用"),
    OLD_PASSWORD_ERROR(10004, "原密码不正确"),
    USER_NOT_FOUND(10005, "用户不存在"),
    ROLE_NOT_FOUND(10006, "角色不存在"),
    ROLE_IN_USE(10007, "角色下存在用户，无法删除"),

    // ==================== 2xxxx 剧本 ====================
    SCRIPT_NOT_FOUND(20001, "剧本不存在"),
    SCRIPT_NOT_ON_SHELF(20002, "剧本未上架，暂不可预约"),
    SCRIPT_STATUS_ILLEGAL(20003, "当前剧本状态不允许该操作"),
    SCRIPT_PLAYER_RANGE_ILLEGAL(20004, "剧本人数范围配置非法"),
    SCRIPT_STOCK_NOT_ENOUGH(20005, "剧本库存不足"),

    // ==================== 3xxxx 拼局 ====================
    GROUP_NOT_FOUND(30001, "拼局不存在"),
    GROUP_STATUS_ILLEGAL(30002, "当前拼局状态不允许该操作"),
    GROUP_FULL(30003, "该拼局已满员"),
    GROUP_ALREADY_JOINED(30004, "您已报名该拼局，请勿重复报名"),
    GROUP_DEADLINE_PASSED(30005, "该拼局已过报名截止时间"),
    GROUP_PLAYER_COUNT_ILLEGAL(30006, "人数不在剧本允许范围内"),
    GROUP_SLOT_OCCUPIED(30007, "该时段已被占用，请选择其他时段"),
    GROUP_LEADER_CANNOT_QUIT(30008, "发起人不能退出拼局，请直接取消"),
    GROUP_QUIT_FORBIDDEN(30009, "开场前 %s 小时内不允许退出拼局"),
    GROUP_NOT_JOINED(30010, "您尚未报名该拼局"),

    // ==================== 4xxxx 订单与支付 ====================
    ORDER_NOT_FOUND(40001, "订单不存在"),
    ORDER_STATUS_ILLEGAL(40002, "当前订单状态不允许该操作"),
    ORDER_ALREADY_PAID(40003, "订单已支付，请勿重复提交"),
    ORDER_EXPIRED(40004, "订单已超时关闭"),
    ORDER_REFUND_EXCEED(40005, "退款金额超过可退金额"),
    ORDER_CALLBACK_SIGN_ERROR(40006, "支付回调校验失败"),
    ORDER_NOT_BELONG_TO_USER(40007, "无权操作他人订单"),
    ORDER_PAY_AMOUNT_ERROR(40008, "支付金额与订单应付金额不一致"),

    // ==================== 5xxxx DM ====================
    DM_NOT_FOUND(50001, "DM 不存在"),
    DM_SCHEDULE_CONFLICT(50002, "DM 排班冲突"),
    DM_ON_LEAVE(50003, "该 DM 在所选时段已请假"),
    SESSION_HAS_DM(50004, "该场次已安排 DM，请先解除"),
    DM_SCHEDULE_HAS_SESSION(50005, "该排班已关联场次，无法删除"),

    // ==================== 6xxxx 会员 ====================
    MEMBER_NOT_FOUND(60001, "会员不存在"),
    MEMBER_BALANCE_NOT_ENOUGH(60002, "储值余额不足"),
    MEMBER_POINTS_NOT_ENOUGH(60003, "可用积分不足"),
    RECHARGE_RULE_NOT_FOUND(60004, "储值规则不存在或已失效"),
    MEMBER_LEVEL_NOT_FOUND(60005, "会员等级不存在"),
    MEMBER_POINTS_DEDUCT_EXCEED(60006, "积分抵扣超出本单可用上限"),

    // ==================== 7xxxx 营销 ====================
    COUPON_NOT_FOUND(70001, "优惠券不存在"),
    COUPON_USED(70002, "该优惠券已被使用"),
    COUPON_EXPIRED(70003, "该优惠券已过期"),
    COUPON_THRESHOLD_NOT_REACHED(70004, "订单金额未达到优惠券使用门槛"),
    COUPON_SCOPE_NOT_MATCH(70005, "该优惠券不适用于当前剧本"),
    COUPON_NOT_BELONG_TO_USER(70006, "优惠券不属于当前用户"),
    COUPON_SOLD_OUT(70007, "优惠券已被领完"),
    COUPON_LIMIT_EXCEED(70008, "超出每人限领数量"),

    // ==================== 8xxxx 社区 ====================
    REVIEW_ORDER_NOT_FINISHED(80001, "只有已完成的订单才能评价"),
    REVIEW_ALREADY_EXISTS(80002, "该订单已评价过，感谢你的分享"),
    CARPOOL_NOT_FOUND(80003, "拼车帖不存在"),
    CARPOOL_STATUS_ILLEGAL(80004, "当前拼车帖状态不允许该操作"),
    REVIEW_NOT_FOUND(80005, "评价不存在"),

    // ==================== 9xxxx 基础设施 ====================
    LOCK_ACQUIRE_FAILED(90001, "当前操作过于频繁，请稍后再试"),
    DUPLICATE_REQUEST(90002, "重复请求，请勿多次提交"),
    OPTIMISTIC_LOCK_CONFLICT(90003, "数据已被其他操作修改，请刷新后重试");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
