package com.jubensha.store.community.service;

import com.jubensha.store.common.result.PageResult;
import com.jubensha.store.community.dto.CarpoolQueryDTO;
import com.jubensha.store.community.dto.CarpoolReplyDTO;
import com.jubensha.store.community.dto.CarpoolSaveDTO;
import com.jubensha.store.community.vo.CarpoolPostVO;
import com.jubensha.store.community.vo.CarpoolReplyVO;
import java.util.List;

/**
 * CarpoolService 服务接口。
 */
public interface CarpoolService {

    PageResult<CarpoolPostVO> page(CarpoolQueryDTO query, Long userId);

    CarpoolPostVO detail(Long id, Long userId);

    Long create(CarpoolSaveDTO dto, Long userId);

    void updateStatus(Long id, String status, Long userId, boolean admin);

    Long reply(Long postId, CarpoolReplyDTO dto, Long userId);

    List<CarpoolReplyVO> replies(Long postId);

    void delete(Long id);
}
