package com.jubensha.store.dm.service;

import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.dm.dto.DmQueryDTO;
import com.jubensha.store.dm.dto.DmSaveDTO;
import com.jubensha.store.dm.entity.DmProfile;
import com.jubensha.store.dm.vo.DmDetailVO;
import com.jubensha.store.dm.vo.DmVO;
import java.math.BigDecimal;

/**
 * DmService 服务接口。
 */
public interface DmService {

    PageResult<DmVO> page(DmQueryDTO query);

    DmDetailVO detail(Long id, boolean withSchedule);

    DmProfile findByUserId(Long userId);

    Long create(DmSaveDTO dto);

    void update(Long id, DmSaveDTO dto);

    void increaseSession(Long dmId, int players);

    void refreshRating(Long dmId, BigDecimal avgScore, int count, BigDecimal goodRate);
}
