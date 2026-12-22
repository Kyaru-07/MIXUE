package com.mixue.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Recipe;
import com.mixue.bean.Role;
import com.mixue.bean.Product;
import com.mixue.bean.User;
import com.mixue.service.MaterialService;
import com.mixue.service.ProductService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(urlPatterns = {"/secure/product/list", "/secure/product/edit"})
public class ProductServlet extends HttpServlet{
	private static final long serialVersionUID = 1L;
	private final ProductService service = new ProductService();
	private final MaterialService materialService = new MaterialService();
	
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException{
		User user = currentUser(req);
		if(user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		String path = req.getServletPath();
		try {
			if("/secure/product/edit".equals(path)) {
				if (!canWrite(user)) {
					resp.sendError(HttpServletResponse.SC_FORBIDDEN);
					return;
				}
				String id = req.getParameter("id");
				Product p = null;
				List<Recipe> recipes = new ArrayList<>();
				if(id != null && !id.isBlank()) {
					p = service.findById(Integer.parseInt(id));
					if (p != null) {
						recipes = service.recipesOf(p.getId());
					}
				}
				req.setAttribute("product", p);
				req.setAttribute("recipes", recipes);
				req.setAttribute("materials", materialService.list());
				req.getRequestDispatcher("/secure/productEdit.jsp").forward(req, resp);
				return;
			}
			List<Product> list = service.listAll();
			req.setAttribute("list", list);
			req.getRequestDispatcher("/secure/productList.jsp").forward(req, resp);
		}catch (SQLException e) {
			throw new ServletException(e);
		}
	}
	
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException{
		User user = currentUser(req);
		if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }
		if (!canWrite(user)) {
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
        Product p = new Product();
        String id = req.getParameter("id");
        if (id != null && !id.isBlank()) {
            p.setId(Integer.parseInt(id));
        }
        p.setName(trim(req.getParameter("name")));
        p.setPrice(parseDecimal(req.getParameter("price")));
        p.setStatus("1".equals(req.getParameter("status")) ? 1 : 0);

        List<Recipe> recipes = parseRecipes(req);

        try {
            String err = service.save(p, recipes);
            if (err != null) {
                String[] parts = err.split("\\|", 2);
                req.setAttribute("errorField", parts.length > 1 ? parts[0] : null);
                req.setAttribute("message", parts.length > 1 ? parts[1] : err);
                req.setAttribute("product", p);
                req.setAttribute("recipes", recipes);
                req.setAttribute("materials", materialService.list());
                req.getRequestDispatcher("/secure/productEdit.jsp").forward(req, resp);
                return;
            }
            resp.sendRedirect(req.getContextPath() + "/secure/product/list?ok=1");
        } catch (SQLException e) {
            throw new ServletException(e);
        }
	}

	private List<Recipe> parseRecipes(HttpServletRequest req) {
		List<Recipe> recipes = new ArrayList<>();
		String[] mids = req.getParameterValues("recipeMaterialId");
		String[] qtys = req.getParameterValues("recipeQty");
		if (mids == null) {
			return recipes;
		}
		for (int i = 0; i < mids.length; i++) {
			String m = mids[i] == null ? "" : mids[i].trim();
			String q = (qtys != null && i < qtys.length && qtys[i] != null) ? qtys[i].trim() : "";
			if (m.isEmpty() && q.isEmpty()) {
				continue;
			}
			Recipe r = new Recipe();
			try {
				r.setMaterialId(Integer.parseInt(m));
			} catch (NumberFormatException e) {
				r.setMaterialId(0);
			}
			r.setQtyPerUnit(parseDecimal(q));
			recipes.add(r);
		}
		return recipes;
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
        return Role.BOSS.equals(Role.of(user.getRole()));
    }
}
