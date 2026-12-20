package com.mixue.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Role;
import com.mixue.bean.Material;
import com.mixue.bean.User;
import com.mixue.service.MaterialService;
import com.mixue.bean.Scope;
import com.mixue.service.StockService;
import com.mixue.service.StoreService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/secure/material/list")
public class MaterialServlet extends HttpServlet{
	private static final long serialVersionUID = 1L;
	private final MaterialService service = new MaterialService();
	
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException{
		User user = currentUser(req);
		if(user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		try {
			List<Material> list = service.list();
			req.setAttribute("list", list);
			Material editing = null;
			String id = req.getParameter("edit");
			if(id != null && !id.isBlank() && canWrite(user)) {
				editing = service.findById(Integer.parseInt(id));
			}
			req.setAttribute("editing", editing);
			req.getRequestDispatcher("/secure/materialList.jsp").forward(req, resp);
		}catch (SQLException e) {
			throw new ServletException(e);
		}
	}
	
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException{
		User user = currentUser(req);
		if(user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		if (!canWrite(user)) {
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		Material m = new Material();
		String id = req.getParameter("id");
		if(id != null && !id.isBlank()) {
			m.setId(Integer.parseInt(id));
		}
		m.setName(trim(req.getParameter("name")));
		m.setUnit(trim(req.getParameter("unit")));
		m.setUnitPrice(parseDecimal(req.getParameter("unitPrice")));
		m.setWarnQty(parseDecimal(req.getParameter("warnQty")));
		m.setStatus("1".equals(req.getParameter("status")) ? 1 : 0);
		try {
			String err = service.save(m);
			if(err != null) {
				String[] parts = err.split("\\|", 2);
				Scope scope = Scope.of(Role.of(user.getRole()));
				StockService stockService = new StockService();
				req.setAttribute("errorField", parts.length > 1 ? parts[0] : null);
				req.setAttribute("message", parts.length > 1 ? parts[1] : err);
                req.setAttribute("editing", m);
                req.setAttribute("openForm", "material");
                req.setAttribute("materials", service.list());
                req.setAttribute("list", stockService.list(scope, user.getStoreId(), user.getRegion()));
                req.setAttribute("logs", stockService.logs(scope, user.getStoreId(), user.getRegion(), 20));
                req.setAttribute("stores", StoreService.choices(user));
                req.getRequestDispatcher("/secure/stockList.jsp").forward(req, resp);
                return;
			}
			resp.sendRedirect(req.getContextPath() + "/secure/stockList?ok=1");
		}catch (SQLException e) {
            throw new ServletException(e);
        }
	}
	
	private User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }

    private static BigDecimal parseDecimal(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    private static boolean canWrite(User user) {
        Role role = Role.of(user.getRole());
        return role == Role.BOSS || role == Role.REGION;
    }
}
