package com.mixue.servlet;

import java.io.IOException;

import com.mixue.bean.User;
import com.mixue.filter.LoginFilter;
import com.mixue.service.UserService;
import com.mixue.util.Validate;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/secure/profile")
public class ProfileServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		String tab = req.getParameter("tab");
		if ("username".equals(tab)) {
			req.getRequestDispatcher("/secure/profileUsername.jsp").forward(req, resp);
			return;
		}
		if ("password".equals(tab)) {
			req.getRequestDispatcher("/secure/profilePassword.jsp").forward(req, resp);
			return;
		}
		req.getRequestDispatcher("/secure/profile.jsp").forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		HttpSession session = req.getSession(false);
		User user = session == null ? null : (User) session.getAttribute(LoginFilter.LOGIN_USER);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp?error=illegal");
			return;
		}
		String action = req.getParameter("action");
		if ("username".equals(action)) {
			String newUsername = req.getParameter("newUsername");
			String error = UserService.changeUsername(user, newUsername);
			if (error != null) {
				req.setAttribute("usernameError", error);
				req.setAttribute("newUsername", newUsername == null ? "" : newUsername.trim());
			} else {
				session.setAttribute(LoginFilter.LOGIN_USER, user);
				req.setAttribute("usernameOk", "用户名修改成功，下次登录请使用新用户名");
			}
			req.getRequestDispatcher("/secure/profileUsername.jsp").forward(req, resp);
			return;
		}

		// 修改密码（与 /secure/password 同一套校验）
		boolean mustChange = user.getMustChangePwd() == 1;
		String oldPassword = req.getParameter("oldPassword");
		String newPassword = req.getParameter("newPassword");
		String confirmPassword = req.getParameter("confirmPassword");

		String error = null;
		String field = null;
		if (!mustChange && (oldPassword == null || oldPassword.isEmpty())) {
			error = "请输入原密码";
			field = "oldPassword";
		} else if (newPassword == null || newPassword.isEmpty()) {
			error = "请输入新密码";
			field = "newPassword";
		} else if (!newPassword.equals(confirmPassword)) {
			error = "两次输入的新密码不一致";
			field = "confirmPassword";
		} else {
			error = Validate.checkPassword(newPassword);
			field = "newPassword";
		}
		if (error == null) {
			error = UserService.changePassword(user, oldPassword, newPassword, mustChange);
			field = (error == null) ? null : (error.contains("原密码") ? "oldPassword" : "newPassword");
		}
		if (error != null) {
			req.setAttribute("error", error);
			req.setAttribute("errorField", field);
		} else {
			session.setAttribute(LoginFilter.LOGIN_USER, user);
			req.setAttribute("ok", "密码修改成功，下次请使用新密码登录");
		}
		req.getRequestDispatcher("/secure/profilePassword.jsp").forward(req, resp);
	}
}
