package com.mixue.servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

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

		// 统计方式：按日（选择某个日期，统计当天）/ 按月（选择某个月，统计整月）
		LocalDate today = LocalDate.now();
		String mode = "month".equals(req.getParameter("mode")) ? "month" : "day";
		LocalDate from;
		LocalDate to;
		String spanLabel;
		String selDate;
		String selMonth;
		if ("month".equals(mode)) {
			YearMonth ym;
			try {
				String month = req.getParameter("month");
				ym = (month == null || month.isEmpty()) ? YearMonth.from(today) : YearMonth.parse(month);
			} catch (DateTimeParseException e) {
				ym = YearMonth.from(today);
			}
			from = ym.atDay(1);
			to = ym.atEndOfMonth();
			spanLabel = "按月";
			selMonth = ym.toString();
			selDate = today.toString();
		} else {
			LocalDate day;
			try {
				String date = req.getParameter("date");
				day = (date == null || date.isEmpty()) ? today : LocalDate.parse(date);
			} catch (DateTimeParseException e) {
				day = today;
			}
			from = day;
			to = day;
			spanLabel = "按日";
			selDate = day.toString();
			selMonth = YearMonth.from(day).toString();
		}
		req.setAttribute("mode", mode);
		req.setAttribute("selDate", selDate);
		req.setAttribute("selMonth", selMonth);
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