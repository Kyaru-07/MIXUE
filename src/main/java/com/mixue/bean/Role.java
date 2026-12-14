package com.mixue.bean;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 用户角色，与 sys_user.role 的 ENUM 值一一对应。
 * 角色到权限点的映射放在这里，不建权限表。
 */
public enum Role {
    BOSS("老板"),
    REGION("区域经理"),
    STORE("店长"),
    STAFF("店员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 老板和区域经理登录后进驾驶舱，店长和店员进业务选择页 */
    public boolean isDashboardHome() {
        return this == BOSS || this == REGION;
    }

    /** 权限码用名字（STORE_EDIT 等），与 Perm.name() 对齐 */
    public static Role of(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Role.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static final Map<Role, Set<Perm>> PERMS = new EnumMap<>(Role.class);

    static {
        PERMS.put(BOSS, EnumSet.allOf(Perm.class));
        PERMS.put(REGION, EnumSet.of(
                Perm.STORE_EDIT, Perm.EMP_CREATE, Perm.EMP_EDIT,
                Perm.MATERIAL_VIEW, Perm.STOCK_IN, Perm.STOCK_VIEW,
                Perm.STOCK_ADJUST, Perm.PRODUCT_VIEW, Perm.SALE_CREATE,
                Perm.REPORT_VIEW, Perm.PWD_CHANGE));
        PERMS.put(STORE, EnumSet.of(
                Perm.EMP_CREATE, Perm.EMP_EDIT,
                Perm.MATERIAL_VIEW, Perm.STOCK_IN, Perm.STOCK_VIEW,
                Perm.STOCK_ADJUST, Perm.PRODUCT_VIEW, Perm.SALE_CREATE,
                Perm.REPORT_VIEW, Perm.PWD_CHANGE));
        PERMS.put(STAFF, EnumSet.of(
                Perm.STOCK_VIEW, Perm.SALE_CREATE, Perm.REPORT_VIEW, Perm.PWD_CHANGE));
    }

    public boolean can(Perm perm) {
        return perm != null && PERMS.get(this).contains(perm);
    }
}
