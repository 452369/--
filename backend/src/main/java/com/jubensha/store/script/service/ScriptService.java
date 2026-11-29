package com.jubensha.store.script.service;

import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.script.dto.ScriptQueryDTO;
import com.jubensha.store.script.dto.ScriptRecordDTO;
import com.jubensha.store.script.dto.ScriptSaveDTO;
import com.jubensha.store.script.dto.ScriptStatusDTO;
import com.jubensha.store.script.entity.Script;
import com.jubensha.store.script.vo.ScriptDetailVO;
import com.jubensha.store.script.vo.ScriptRecordVO;
import com.jubensha.store.script.vo.ScriptVO;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * ScriptService 服务接口。
 */
public interface ScriptService {

    PageResult<ScriptVO> page(ScriptQueryDTO query);

    ScriptDetailVO detail(Long id);

    List<ScriptVO> recommend(int limit);

    Long create(ScriptSaveDTO dto);

    void update(Long id, ScriptSaveDTO dto);

    void delete(Long id);

    void changeStatus(Long id, ScriptStatusDTO dto, Long operatorId);

    List<ScriptRecordVO> records(Long scriptId);

    Long addRecord(Long scriptId, ScriptRecordDTO dto, Long operatorId);

    Map<String, Object> dict();

    Script require(Long id);

    Script requireBookable(Long id);

    void increaseSales(Long scriptId, int players, BigDecimal revenue);

    void refreshRating(Long scriptId, BigDecimal avgScore, int ratingCount);
}
