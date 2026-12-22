package com.mixue.servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;

import com.mixue.bean.Role;
import com.mixue.bean.Scope;
import com.mixue.bean.User;
import com.mixue.service.ReportService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/secure/reportDaily")
public class ReportServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		User user = currentUser(req);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		Scope scope = Scope.of(Role.of(user.getRole()));
		Integer staffId = scope == Scope.SELF ? user.getId() : null;

		// 时间跨度：today（当天）/ 7（近 7 天，含当天）/ 30（近 30 天，含当天）
		String span = req.getParameter("span");
		LocalDate today = LocalDate.now();
		LocalDate to = today;
		LocalDate from;
		String spanLabel;
		if ("7".equals(span)) {
			from = today.minusDays(6);
			spanLabel = "近 7 天";
		} else if ("30".equals(span)) {
			from = today.minusDays(29);
			spanLabel = "近 30 天";
		} else {
			span = "today";
			from = today;
			spanLabel = "当天";
		}
		req.setAttribute("span", span);
		req.setAttribute("spanLabel", spanLabel);
		req.setAttribute("from", from.toString());
		req.setAttribute("to", to.toString());

		try {
			req.setAttribute("kpi", ReportService.dailySummary(scope, user.getStoreId(), user.getRegion(), staffId,
					from, to));
			req.setAttribute("productRank",
					ReportService.productRank(scope, user.getStoreId(), user.getRegion(), staffId, from, to));
			req.getRequestDispatcher("/secure/reportDaily.jsp").forward(req, resp);
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	private User currentUser(HttpServletRequest req) {
		HttpSession session = req.getSession(false);
		return session == null ? null : (User) session.getAttribute("loginUser");
	}
}