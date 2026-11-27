package com.trailmate.gear.service;

import com.trailmate.gear.dto.response.GearCatalogResponse;
import com.trailmate.gear.dto.response.GearChecklistResponse;

public interface GearService {

    GearCatalogResponse getCatalog(Long userId);

    GearChecklistResponse getChecklist(Long userId);

    GearChecklistResponse updatePrepared(Long userId, Long gearItemId, boolean prepared);
}
