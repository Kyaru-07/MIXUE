package com.mixue.util;

import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Perm;
import com.mixue.bean.Role;

public class MenuItem {
	private final String label;
	private final String path;
	private final Perm perm;
	
	public MenuItem(String label,String path,Perm perm) {
		this.label=label;
		this.path=path;
		this.perm=perm;
	}

	public String getLabel() {
		return label;
	}

	public String getPath() {
		return path;
	}

	public Perm getPerm() {
		return perm;
	}
	
	  private static final List<MenuItem> ALL = List.of(
	            new MenuItem("驾驶舱", "/secure/dashboard.jsp", Perm.DASHBOARD_VIEW),
	            new MenuItem("门店维护", "/secure/storeList", Perm.STORE_EDIT),
	            new MenuItem("员工管理", "/secure/employeeList", Perm.EMP_EDIT),
	            new MenuItem("原料管理", "/secure/material/list", Perm.MATERIAL_VIEW),
	            new MenuItem("原料入库", "/secure/stockIn", Perm.STOCK_IN),
	            new MenuItem("库存管理", "/secure/stockList", Perm.STOCK_VIEW),
	            new MenuItem("供应商管理", "/secure/supplierList", Perm.SUPPLIER_VIEW),
	            new MenuItem("商品管理", "/secure/product/list", Perm.PRODUCT_VIEW),
	            new MenuItem("出品录入", "/secure/saleAdd", Perm.SALE_CREATE),
	            new MenuItem("日报查看", "/secure/reportDaily", Perm.REPORT_VIEW),
	            new MenuItem("修改密码", "/secure/password", Perm.PWD_CHANGE));
	  
	  public static List<MenuItem> forRole(Role role){
		  List<MenuItem> out=new ArrayList<>();
		  if(role==null) {
			  return out;
		  }
		  for(MenuItem m:ALL) {
			  if(role.can(m.perm)) {
				  out.add(m);
			  }
		  }
		  return out;
	  }
}
