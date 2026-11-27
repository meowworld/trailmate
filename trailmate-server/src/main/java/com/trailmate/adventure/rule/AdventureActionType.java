package com.trailmate.adventure.rule;

/**
 * 旅程行动类型；可行性校验与数值结算均由服务端规则完成。
 */
public enum AdventureActionType {
    MOVE,
    REST,
    DRINK,
    EAT,
    EXPLORE,
    OBSERVE
}
