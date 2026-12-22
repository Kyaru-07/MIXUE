package com.mixue.servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Perm;
import com.mixue.bean.Product;
import com.mixue.bean.Role;
import com.mixue.bean.Scope;
import com.mixue.bean.Store;
import com.mixue.bean.User;
import com.mixue.service.ProductService;
import com.mixue.service.SaleService;
import com.mixue.service.StoreService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(urlPatterns = {"/secure/saleAdd", "/secure/saleList"})
public class SaleServlet extends HttpServlet{

	private static final long serialVersionUID = 1L;
    private final SaleService saleService = new SaleService();
    private final ProductService productService = new ProductService();

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = currentUser(req);
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }
        Scope scope = Scope.of(Role.of(user.getRole()));
        try {
            if ("/secure/saleAdd".equals(req.getServletPath())) {
                addSaleAddAttrs(req, user);
                req.getRequestDispatcher("/secure/saleAdd.jsp").forward(req, resp);
                return;
            }
            // saleList：SELF 只查本人（staffId 传 user.getId()），其它范围传 null
            Integer staffFilter = scope == Scope.SELF ? user.getId() : null;
            req.setAttribute("list", saleService.list(scope, user.getStoreId(), user.getRegion(), staffFilter));
            req.getRequestDispatcher("/secure/saleList.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }
	
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = currentUser(req);
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }
        if (!"/secure/saleAdd".equals(req.getServletPath())) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        int storeId = resolveStore(user, req.getParameter("storeId"));
        int productId = parseInt(req.getParameter("productId"));
        int qty = parseInt(req.getParameter("qty"));
        String rawQty = req.getParameter("qty");
        try {
            String err = saleService.create(storeId, productId, qty, user.getId());
            if (err != null) {
                String[] parts = err.split("\\|", 2);
                req.setAttribute("errorField", parts.length > 1 ? parts[0] : null);
                req.setAttribute("message", parts.length > 1 ? parts[1] : err);
                req.setAttribute("pickedStoreId", storeId);
                req.setAttribute("pickedProductId", productId);
                req.setAttribute("pickedQty", rawQty);
                addSaleAddAttrs(req, user);
                req.getRequestDispatcher("/secure/saleAdd.jsp").forward(req, resp);
                return;
            }
            Role role = Role.of(user.getRole());
            boolean canList = role != null && role.can(Perm.REPORT_VIEW);
            resp.sendRedirect(req.getContextPath() + (canList ? "/secure/saleList?ok=1" : "/secure/saleAdd?ok=1"));
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    
    private List<Product> enabledProducts() throws SQLException {
        List<Product> out = new ArrayList<>();
        for (Product p : productService.listAll()) {
            if (p.getStatus() == 1) {
                out.add(p);
            }
        }
        return out;
    }
    
    private int resolveStore(User user, String picked) {
        if (user.getStoreId() != null) {
            return user.getStoreId();
        }
        int id = parseInt(picked);
        for (Store s : storeChoices(user)) {
            if (s.getId() == id) {
                return id;
            }
        }
        return 0;
    }

    private void addSaleAddAttrs(HttpServletRequest req, User user) throws SQLException {
        req.setAttribute("products", enabledProducts());
        List<Store> stores = storeChoices(user);
        req.setAttribute("stores", stores);
        boolean locked = user.getStoreId() != null;
        req.setAttribute("storeLocked", locked);
        if (locked && !stores.isEmpty()) {
            req.setAttribute("storeName", stores.get(0).getName());
        }
        Role role = Role.of(user.getRole());
        req.setAttribute("canViewList", role != null && role.can(Perm.REPORT_VIEW));
    }

    private List<Store> storeChoices(User user) {
        Role role = Role.of(user.getRole());
        if (role == Role.BOSS) {
            return StoreService.list(user, null);
        }
        List<Store> one = new ArrayList<>();
        if (user.getStoreId() != null) {
            Store s = StoreService.findById(user.getStoreId());
            if (s != null) {
                one.add(s);
            }
        }
        return one;
    }

    private User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }
}
