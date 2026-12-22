package com.mixue.bean;

/**
 * 权限点，菜单、路由拦截、Service 判断都用它。
 */
public enum Perm {
    DASHBOARD_VIEW("驾驶舱"),
    STORE_EDIT("门店维护"),
    EMP_CREATE("员工新增"),
    EMP_EDIT("员工修改"),
    MATERIAL_VIEW("原料查看"),
    STOCK_IN("原料入库"),
    STOCK_VIEW("库存查看"),
    STOCK_ADJUST("库存调整"),
    SUPPLIER_VIEW("供应商查看"),
    SUPPLIER_EDIT("供应商维护"),
    PRODUCT_VIEW("商品查看"),
    SALE_CREATE("出品录入"),
    REPORT_VIEW("日报查看"),
    PWD_CHANGE("修改密码");

    private final String label;

    Perm(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
