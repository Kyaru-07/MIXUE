package com.mixue.servlet;

import java.io.IOException;

import com.mixue.bean.Store;
import com.mixue.bean.User;
import com.mixue.filter.LoginFilter;
import com.mixue.service.StoreService;
import com.mixue.service.UserService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(urlPatterns = {"/secure/storeList", "/secure/storeEdit"})
public class StoreServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute(LoginFilter.LOGIN_USER);
        if ("/secure/storeList".equals(req.getServletPath())) {
            String keyword = req.getParameter("keyword");
            req.setAttribute("keyword", keyword == null ? "" : keyword.trim());
            req.setAttribute("list", StoreService.list(user, keyword));
            req.setAttribute("saved", "1".equals(req.getParameter("saved")));
            req.getRequestDispatcher("/secure/storeList.jsp").forward(req, resp);
            return;
        }
        String id = req.getParameter("id");
        if (id != null && !id.trim().isEmpty()) {
            int storeId;
            try {
                storeId = Integer.parseInt(id.trim());
            } catch (NumberFormatException e) {
                resp.sendRedirect(req.getContextPath() + "/secure/storeList");
                return;
            }
            Store s = StoreService.get(user, storeId);
            if (s == null) {
                resp.sendRedirect(req.getContextPath() + "/secure/storeList");
                return;
            }
            req.setAttribute("store", s);
        }
        req.setAttribute("regionNames", UserService.regionNames());
        req.getRequestDispatcher("/secure/storeEdit.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute(LoginFilter.LOGIN_USER);
        Store form = new Store();
        String id = req.getParameter("id");
        if (id != null && !id.trim().isEmpty()) {
            try {
                form.setId(Integer.parseInt(id.trim()));
            } catch (NumberFormatException e) {
                form.setId(0);
            }
        }
        form.setCode(req.getParameter("code"));
        form.setName(req.getParameter("name"));
        form.setRegion(req.getParameter("region"));
        form.setAddress(req.getParameter("address"));
        form.setPhone(req.getParameter("phone"));
        form.setStatus("0".equals(req.getParameter("status")) ? 0 : 1);

        String error = StoreService.save(user, form);
        if (error != null) {
            String[] parts = error.split("\\|", 2);
            req.setAttribute("errorField", parts.length > 1 ? parts[0] : null);
            req.setAttribute("message", parts.length > 1 ? parts[1] : error);
            req.setAttribute("error", error);
            req.setAttribute("store", form);
            req.setAttribute("regionNames", UserService.regionNames());
            req.getRequestDispatcher("/secure/storeEdit.jsp").forward(req, resp);
            return;
        }
        resp.sendRedirect(req.getContextPath() + "/secure/storeList?saved=1");
    }
}