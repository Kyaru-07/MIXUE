package com.mixue.servlet;

import java.io.IOException;

import com.mixue.bean.Role;
import com.mixue.bean.User;
import com.mixue.filter.LoginFilter;
import com.mixue.service.LoginResult;
import com.mixue.service.UserService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
	private static final long serialVersionUID=1L;
	
	@Override
	protected void doGet(HttpServletRequest request,HttpServletResponse response)
			throws IOException{
		response.sendRedirect(request.getContextPath()+"/login.jsp");
	}
	
	@Override
	protected void doPost(HttpServletRequest request,HttpServletResponse response)
			throws IOException,ServletException{
		String username=request.getParameter("username");
		String password=request.getParameter("password");
		
		if(isBlank(username)) {
			backToForm(request,response,LoginResult.fail("username","请输入用户名"));
			return;
		}
		if(isBlank(password)) {
			backToForm(request,response,LoginResult.fail("password","请输入密码"));
			return;
		}
		
		LoginResult result=UserService.login(username, password);
		if(!result.isSuccess()) {
			backToForm(request,response,result);
			return;
		}
		
		User user=result.getUser();
		HttpSession session=request.getSession(true);
		request.changeSessionId();
		session.setAttribute(LoginFilter.LOGIN_USER, user);
		
		String target;
		if(user.getMustChangePwd()==1) {
			target="/secure/password.jsp";
		}else {
			target=safeForm(request.getParameter("from"));
			if(target==null) {
				Role role=Role.of(user.getRole());
				target=(role!=null&&role.isDashboardHome())
						?"/secure/dashboard.jsp":"/secure/home.jsp";
			}
		}
		response.sendRedirect(request.getContextPath()+target);
	}

	private String safeForm(String from) {
		if(from==null||from.isEmpty()) {
			return null;
		}
		if(!from.startsWith("/secure/")) {
			return null;
		}
		if(from.contains("//")||from.contains("..")||from.contains("\\")) {
			return null;
		}
		return from;
	}

	private void backToForm(HttpServletRequest request, HttpServletResponse response, 
			LoginResult result) 
	throws ServletException,IOException{
		request.setAttribute("message", result.getMessage());
		request.setAttribute("errorField", result.getField());
		request.getRequestDispatcher("/login.jsp").forward(request,response);
		
	}

	private boolean isBlank(String username) {
		return username==null||username.trim().isEmpty();
	}
}
