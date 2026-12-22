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

@WebServlet("/secure/password")
public class PasswordServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("check".equals(request.getParameter("action"))) {
            checkAjax(request, response);
            return;
        }
        request.getRequestDispatcher("/secure/password.jsp").forward(request, response);
    }

    /** 失焦 AJAX 校验：逐个字段返回 "ok" 或错误提示 */
    private void checkAjax(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        response.setContentType("text/plain; charset=UTF-8");
        HttpSession session = request.getSession(false);
        User user = (session == null) ? null
                : (User) session.getAttribute(LoginFilter.LOGIN_USER);
        if (user == null) {
            response.getWriter().write("登录已失效，请重新登录");
            return;
        }
        boolean mustChange = user.getMustChangePwd() == 1;
        String field = request.getParameter("field");
        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");
        String error = null;
        if ("oldPassword".equals(field)) {
            if (!mustChange) {
                if (oldPassword == null || oldPassword.isEmpty()) {
                    error = "请输入原密码";
                } else if (!UserService.checkOldPassword(user, oldPassword)) {
                    error = "原密码不正确";
                }
            }
        } else if ("newPassword".equals(field)) {
            if (newPassword == null || newPassword.isEmpty()) {
                error = "请输入新密码";
            } else {
                error = Validate.checkPassword(newPassword);
            }
        } else if ("confirmPassword".equals(field)) {
            if (confirmPassword == null || confirmPassword.isEmpty()) {
                error = "请再次输入密码";
            } else if (!confirmPassword.equals(newPassword)) {
                error = "两次输入的新密码不一致";
            }
        }
        response.getWriter().write(error == null ? "ok" : error);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        User user = (session == null) ? null
                : (User) session.getAttribute(LoginFilter.LOGIN_USER);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp?error=illegal");
            return;
        }

        boolean mustChange=user.getMustChangePwd()==1;
        
        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        String error = null;
        String field = null;
        if (!mustChange&&(oldPassword == null || oldPassword.isEmpty())) {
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
            error = UserService.changePassword(user, oldPassword, newPassword,mustChange);
            field = (error == null) ? null : (error.contains("原密码") ? "oldPassword" : "newPassword");
        }

        if (error != null) {
            request.setAttribute("error", error);
            request.setAttribute("errorField", field);
            request.getRequestDispatcher("/secure/password.jsp").forward(request, response);
            return;
        }

        session.setAttribute(LoginFilter.LOGIN_USER, user);

        request.setAttribute("ok", "密码修改成功，下次请使用新密码登录");
        request.getRequestDispatcher("/secure/password.jsp").forward(request, response);
    }
}
