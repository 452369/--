package com.jubensha.store.system.service;

import com.jubensha.store.system.dto.ConfigSaveDTO;
import com.jubensha.store.system.vo.ConfigVO;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * SystemConfigService 服务接口。
 */
public interface SystemConfigService {

    Map<String, String> loadAll();

    String getString(String key, String defaultValue);

    int getInt(String key, int defaultValue);

    boolean getBoolean(String key, boolean defaultValue);

    BigDecimal getDecimal(String key, BigDecimal defaultValue);

    List<ConfigVO> list(String group);

    int save(ConfigSaveDTO dto);

    void evictCache();

    BigDecimal getMoney(String key, BigDecimal defaultValue);
}
