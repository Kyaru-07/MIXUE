package com.mixue.filter;

import com.mixue.bean.User;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebFilter("/secure/*")
public class LoginFilter implements Filter {
	public static final String LOGIN_USER="loginUser";
	
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);
        Object user = session == null ? null : session.getAttribute(LOGIN_USER);

        if (user == null) {
            String target = req.getRequestURI().substring(req.getContextPath().length());
            if (req.getQueryString() != null) {
                target = target + "?" + req.getQueryString();
            }
            String from = URLEncoder.encode(target, StandardCharsets.UTF_8);
            resp.sendRedirect(req.getContextPath() + "/login.jsp?from=" + from);
            return;
        }
        
        User loginUser=(User) user;
        String path=req.getRequestURI().substring(req.getContextPath().length());
        if(loginUser.getMustChangePwd()==1&&!path.startsWith("/secure/password")) {
        	resp.sendRedirect(req.getContextPath()+"/secure/password.jsp");
        	return;
        }
        
        chain.doFilter(request, response);
    }
}
