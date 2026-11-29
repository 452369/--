package com.jubensha.store.common.enums;

import com.baomidou.mybatisplus.annotation.IEnum;

/**
 * 业务枚举统一契约。
 * <p>实现该接口的枚举可直接映射到数据库 varchar 字段（MyBatis-Plus {@code MybatisEnumTypeHandler}），
 * 同时可向前端输出 code/label，避免前端硬编码中文。</p>
 *
 * @param <T> 数据库存储类型，本项目统一使用 String
 */
public interface CodeEnum<T extends java.io.Serializable> extends IEnum<T> {

    /** 存入数据库的值 */
    @Override
    T getValue();

    /** 中文描述，用于日志与前端兜底展示 */
    String getLabel();
}
