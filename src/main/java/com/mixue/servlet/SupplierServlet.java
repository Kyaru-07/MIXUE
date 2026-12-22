package com.mixue.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.mixue.bean.Supplier;
import com.mixue.service.SupplierService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet({ "/secure/supplierList", "/secure/supplierEdit" })
public class SupplierServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private final SupplierService service = new SupplierService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String path = req.getServletPath();
		try {
			if ("/secure/supplierEdit".equals(path)) {
				String id = req.getParameter("id");
				Supplier s = null;
				if (id != null && !id.isBlank()) {
					try {
						s = service.findById(Integer.parseInt(id.trim()));
					} catch (NumberFormatException e) {
						resp.sendError(HttpServletResponse.SC_NOT_FOUND);
						return;
					}
				}
				if (s == null) {
					s = new Supplier();
					s.setStatus(1);
				}
				req.setAttribute("supplier", s);
				req.getRequestDispatcher("/secure/supplierEdit.jsp").forward(req, resp);
				return;
			}
			String keyword = req.getParameter("keyword");
			req.setAttribute("keyword", keyword);
			req.setAttribute("list", service.list(keyword));
			req.getRequestDispatcher("/secure/supplierList.jsp").forward(req, resp);
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		if (!"/secure/supplierEdit".equals(req.getServletPath())) {
			resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
			return;
		}
		req.setCharacterEncoding("UTF-8");
		Supplier s = new Supplier();
		String id = req.getParameter("id");
		if (id != null && !id.isBlank()) {
			try {
				s.setId(Integer.parseInt(id.trim()));
			} catch (NumberFormatException e) {
				resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
		}
		s.setName(req.getParameter("name"));
		s.setContact(req.getParameter("contact"));
		s.setPhone(req.getParameter("phone"));
		s.setRegion(req.getParameter("region"));
		s.setAddress(req.getParameter("address"));
		s.setRemark(req.getParameter("remark"));
		s.setStatus("0".equals(req.getParameter("status")) ? 0 : 1);
		try {
			String err = service.save(s);
			if (err != null) {
				String[] parts = err.split("\\|", 2);
				req.setAttribute("errorField", parts.length > 1 ? parts[0] : null);
				req.setAttribute("message", parts.length > 1 ? parts[1] : err);
				req.setAttribute("supplier", s);
				req.getRequestDispatcher("/secure/supplierEdit.jsp").forward(req, resp);
				return;
			}
			resp.sendRedirect(req.getContextPath() + "/secure/supplierList?ok=1");
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}
}
