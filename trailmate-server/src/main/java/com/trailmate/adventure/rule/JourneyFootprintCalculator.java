package com.trailmate.adventure.rule;

import com.trailmate.adventure.entity.AdventureActionLog;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 足迹规则：起点默认已到达；移动日志的出发地和目的地；探索日志形成已探索集合。
 */
public final class JourneyFootprintCalculator {

    private JourneyFootprintCalculator() {
    }

    /**
     * 按首次出现顺序计算已到达地点；同一地点重复到达只保留一次。
     *
     * @param startLocationId 场景起点
     * @param logs            本次旅程按时间正序的行动日志
     * @return 去重后的已到达地点 ID
     */
    public static LinkedHashSet<Long> visitedLocationIds(Long startLocationId,
                                                         Collection<AdventureActionLog> logs) {
        LinkedHashSet<Long> visited = new LinkedHashSet<>();
        if (startLocationId != null) {
            visited.add(startLocationId);
        }
        if (logs == null) {
            return visited;
        }
        for (AdventureActionLog log : logs) {
            if (log.getFromLocationId() != null) {
                visited.add(log.getFromLocationId());
            }
            if (log.getToLocationId() != null) {
                visited.add(log.getToLocationId());
            }
        }
        return visited;
    }

    /**
     * 计算本次旅程探索过的不同地点。
     *
     * @param logs 本次旅程的行动日志
     * @return 去重后的已探索地点 ID
     */
    public static Set<Long> exploredLocationIds(Collection<AdventureActionLog> logs) {
        if (logs == null) {
            return Set.of();
        }
        return logs.stream()
                .filter(log -> "EXPLORE".equals(log.getActionType()))
                .map(AdventureActionLog::getFromLocationId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
