package com.mixue.bean;

/**
 * 数据范围，Service 层拼 SQL 条件时用。
 */
public enum Scope {
    ALL, REGION, STORE, SELF;

    public static Scope of(Role role) {
        if (role == null) {
            return SELF;
        }
        return switch (role) {
            case BOSS -> ALL;
            case REGION -> REGION;
            case STORE -> STORE;
            case STAFF -> SELF;
        };
    }
}
