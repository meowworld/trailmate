package com.trailmate.adventure.dto.response;

import java.util.List;

/**
 * 行动日志分页结果，按时间倒序。
 */
public record AdventureLogPageResponse(
        List<AdventureLogResponse> items,
        long total,
        int page,
        int pageSize
) {
}
