package com.mixue.servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

import com.mixue.bean.Kpi;
import com.mixue.bean.Perm;
import com.mixue.bean.Role;
import com.mixue.bean.Scope;
import com.mixue.bean.StockWarn;
import com.mixue.bean.StoreRank;
import com.mixue.bean.User;
import com.mixue.filter.LoginFilter;
import com.mixue.service.ReportService;
import com.mixue.util.MenuItem;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 老板驾驶舱：Controller 负责取数（ReportService）与权限判断，JSP 只负责渲染。
 */
@WebServlet("/secure/dashboard")
public class DashboardServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		HttpSession session = req.getSession(false);
		User user = session == null ? null : (User) session.getAttribute(LoginFilter.LOGIN_USER);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp?error=illegal");
			return;
		}
		Role role = Role.of(user.getRole());
		if (role == null || !role.can(Perm.DASHBOARD_VIEW)) {
			resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
			req.setAttribute("deniedPerm", Perm.DASHBOARD_VIEW.getLabel());
			req.getRequestDispatcher("/403.jsp").forward(req, resp);
			return;
		}

		Scope sc = Scope.of(role);
		Kpi kpi = new Kpi();
		List<StoreRank> ranks = Collections.emptyList();
		List<StockWarn> warns = Collections.emptyList();
		String loadError = null;
		try {
			kpi = ReportService.todaySummary(sc, user.getStoreId(), user.getRegion());
			ranks = ReportService.storeRank(sc, user.getStoreId(), user.getRegion(), 5);
			warns = ReportService.stockWarnings(sc, user.getStoreId(), user.getRegion());
		} catch (SQLException e) {
			loadError = "数据加载失败：" + e.getMessage();
		}

		req.setAttribute("dashUser", user);
		req.setAttribute("dashRole", role);
		req.setAttribute("menuItems", MenuItem.forRole(role));
		req.setAttribute("kpi", kpi);
		req.setAttribute("ranks", ranks);
		req.setAttribute("warns", warns);
		req.setAttribute("loadError", loadError);
		req.getRequestDispatcher("/secure/dashboard.jsp").forward(req, resp);
	}
}
