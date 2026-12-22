package com.mixue.filter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.mixue.bean.Perm;
import com.mixue.bean.Role;
import com.mixue.bean.Store;
import com.mixue.bean.User;
import com.mixue.dao.UserDao;
import com.mixue.service.StoreService;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class AuthFilter implements Filter{
	private static final Map<String,Perm> RULES=new LinkedHashMap<>();
	
	 static {
	        // 首页（老板数据概览）
	        RULES.put("/secure/dashboard", Perm.DASHBOARD_VIEW);
	        RULES.put("/secure/dashboard.jsp", Perm.DASHBOARD_VIEW);
	        // 门店
	        RULES.put("/secure/storeList",  Perm.STORE_EDIT);
	        RULES.put("/secure/storeEdit",  Perm.STORE_EDIT);
	        // 员工
	        RULES.put("/secure/employeeList", Perm.EMP_EDIT);
	        RULES.put("/secure/employeeEdit", Perm.EMP_EDIT);
	        RULES.put("/secure/employeeLeaveRecords", Perm.EMP_EDIT);
	        // 原料/库存
	        RULES.put("/secure/material/list", Perm.MATERIAL_VIEW);
	        RULES.put("/secure/material/edit", Perm.MATERIAL_VIEW);
	        RULES.put("/secure/stockList",    Perm.STOCK_VIEW);
	        RULES.put("/secure/stockIn",      Perm.STOCK_IN);
	        RULES.put("/secure/stockAdjust",  Perm.STOCK_ADJUST);
	        // 商品
	        RULES.put("/secure/product/list", Perm.PRODUCT_VIEW);
	        RULES.put("/secure/product/edit", Perm.PRODUCT_VIEW);
	        // 销售
	        RULES.put("/secure/saleAdd",  Perm.SALE_CREATE);
	        RULES.put("/secure/saleList", Perm.REPORT_VIEW);
	        // 供应商
	        RULES.put("/secure/supplierList", Perm.SUPPLIER_VIEW);
	        RULES.put("/secure/supplierList.jsp", Perm.SUPPLIER_VIEW);
	        RULES.put("/secure/supplierEdit", Perm.SUPPLIER_EDIT);
	        RULES.put("/secure/supplierEdit.jsp", Perm.SUPPLIER_EDIT);
	        // 报表与密码
	        RULES.put("/secure/reportDaily", Perm.REPORT_VIEW);
	        RULES.put("/secure/password",    Perm.PWD_CHANGE);
	        RULES.put("/secure/profile",     Perm.PWD_CHANGE);
	    }
	 
	 @Override
	 public void doFilter(ServletRequest request,ServletResponse response,FilterChain chain)
	 		throws IOException,ServletException{
		 HttpServletRequest req=(HttpServletRequest) request;
		 HttpServletResponse resp=(HttpServletResponse) response;
		 
		 HttpSession session=req.getSession(false);
		 User user=(session==null)?null:(User)session.getAttribute(LoginFilter.LOGIN_USER);
		 if(user==null) {
			 resp.sendRedirect(req.getContextPath()+"/login.jsp?error=illegal");
			 return;
		 }
		 
		 User fresh=UserDao.findById(user.getId());
		 if(fresh==null) {
			 session.invalidate();
			 resp.sendRedirect(req.getContextPath()+"/login.jsp?error=illegal");
			 return;
		 }
		 user=fresh;
		 session.setAttribute(LoginFilter.LOGIN_USER, fresh);

		 // 顶部栏/个人信息要显示门店名：由过滤器统一查好放进 request，视图不再调 Service
		 if (user.getStoreId() != null) {
			 Store store = StoreService.findById(user.getStoreId());
			 request.setAttribute("loginStoreName", store == null ? "" : store.getName());
		 }
		 
		 // 已登录但账号被停用 → 立即踢下线
		 if(user.getStatus()==0) {
			 session.invalidate();
			 resp.sendRedirect(req.getContextPath()+"/login.jsp?error=disabled");
			 return;
		 }
		 
		 String path=req.getRequestURI().substring(req.getContextPath().length());
		 Perm need=match(path);
		 if(need!=null) {
			 Role role=Role.of(user.getRole());
			 if(role==null||!role.can(need)) {
				 resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
				 request.setAttribute("deniedPerm", need.getLabel());
				 request.getRequestDispatcher("/403.jsp").forward(request, response);
				 return;
			 }
		 }
		 chain.doFilter(request, response);
	 }

	 private Perm match(String path) {
		 // 先精确命中
		 Perm hit = RULES.get(path);
		 if (hit != null) {
			 return hit;
		 }
		 // 未映射的 .jsp 直连一律拦截（防止绕过 Servlet 直接访问 JSP）
		 if (path.endsWith(".jsp")) {
			 return Perm.PWD_CHANGE;
		 }
		 return null;
	 }
}
