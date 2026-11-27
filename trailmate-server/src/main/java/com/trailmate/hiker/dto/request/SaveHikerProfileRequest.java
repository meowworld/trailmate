package com.trailmate.hiker.dto.request;

import com.trailmate.hiker.enums.AdventureStyle;
import com.trailmate.hiker.enums.ExperienceLevel;
import com.trailmate.hiker.enums.FitnessLevel;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SaveHikerProfileRequest(
        @NotNull(message = "请选择户外经验等级")
        ExperienceLevel experienceLevel,

        @NotNull(message = "请选择体能自评")
        FitnessLevel fitnessLevel,

        @NotNull(message = "请选择冒险风格")
        AdventureStyle adventureStyle,

        @Size(max = 50, message = "性格标签不能超过 50 个字符")
        String personality
) {
}
