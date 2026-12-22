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
    HR("人事经理"),
    REGION("区域经理"),
    PURCHASE("采购经理"),
    STORE("店长");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 首页按身份区分：老板进数据概览（dashboard.jsp），其余角色进业务选择（home.jsp） */
    public boolean isDashboardHome() {
        return this == BOSS;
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
        // 老板拥有全部功能（含以后新增的权限点）
        PERMS.put(BOSS, EnumSet.allOf(Perm.class));
        PERMS.put(HR, EnumSet.of(
                Perm.EMP_CREATE, Perm.EMP_EDIT, Perm.PWD_CHANGE));
        PERMS.put(REGION, EnumSet.of(
                Perm.STORE_EDIT, Perm.EMP_CREATE, Perm.EMP_EDIT, Perm.STOCK_VIEW, Perm.STOCK_ADJUST,
                Perm.PRODUCT_VIEW, Perm.REPORT_VIEW, Perm.PWD_CHANGE));
        PERMS.put(PURCHASE, EnumSet.of(
                Perm.MATERIAL_VIEW, Perm.STOCK_IN, Perm.STOCK_VIEW,
                Perm.SUPPLIER_VIEW, Perm.SUPPLIER_EDIT, Perm.PWD_CHANGE));
        PERMS.put(STORE, EnumSet.of(
                Perm.STOCK_VIEW, Perm.STOCK_ADJUST,
                Perm.SALE_CREATE, Perm.PWD_CHANGE));
    }

    public boolean can(Perm perm) {
        return perm != null && PERMS.get(this).contains(perm);
    }
}
