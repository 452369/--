package com.jubensha.store.community.service;

import com.jubensha.store.community.vo.RankingItemVO;
import java.util.List;

/**
 * RankingService 服务接口。
 */
public interface RankingService {

    List<RankingItemVO> scriptRanking(String type, int limit);

    List<RankingItemVO> dmRanking(int limit);
}
