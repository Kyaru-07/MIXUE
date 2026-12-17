package com.mixue.filter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.mixue.bean.Perm;
import com.mixue.bean.Role;
import com.mixue.bean.User;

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
	        RULES.put("/secure/store", Perm.STORE_EDIT);
	        RULES.put("/secure/employee", Perm.EMP_EDIT);
	        RULES.put("/secure/material", Perm.MATERIAL_VIEW);
	        RULES.put("/secure/product", Perm.PRODUCT_VIEW);
	        RULES.put("/secure/stockIn", Perm.STOCK_IN);
	        RULES.put("/secure/stockAdjust", Perm.STOCK_ADJUST);
	        RULES.put("/secure/stock", Perm.STOCK_VIEW);
	        RULES.put("/secure/sale", Perm.SALE_CREATE);
	        RULES.put("/secure/report", Perm.REPORT_VIEW);
	        RULES.put("/secure/password", Perm.PWD_CHANGE);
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
		 Perm hit=null;
		 int best=-1;
		 for(Map.Entry<String, Perm>e:RULES.entrySet()) {
			 if(path.startsWith(e.getKey())&&e.getKey().length()>best) {
				 best=e.getKey().length();
				 hit=e.getValue();
			 }
		 }
		 return hit;
	 }
}
