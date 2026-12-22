package com.mixue.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Role;
import com.mixue.bean.Scope;
import com.mixue.bean.Store;
import com.mixue.bean.User;
import com.mixue.service.MaterialService;
import com.mixue.service.StockService;
import com.mixue.service.StoreService;
import com.mixue.service.SupplierService;
import com.mixue.dao.StoreDao;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet(urlPatterns = {"/secure/stockList", "/secure/stockIn", "/secure/stockAdjust"})
public class StockServlet extends HttpServlet{	
		private static final long serialVersionUID = 1L;
	private final StockService service = new StockService();
	private final MaterialService materialService = new MaterialService();
	private final SupplierService supplierService = new SupplierService();
		
		protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException{
			User user = currentUser(req);
			if(user == null) {
				resp.sendRedirect(req.getContextPath() + "/login.jsp");
				return;
			}
			Scope scope = Scope.of(Role.of(user.getRole()));
			String path = req.getServletPath();
			try {
				if("/secure/stockIn".equals(path)) {
					req.setAttribute("materials", materialService.list());
					req.setAttribute("stores", storeChoices(user));
					req.setAttribute("suppliers", supplierService.listEnabled());
					forward(req, resp, "/secure/stockIn.jsp");
					return;
				}
				if("/secure/stockAdjust".equals(path)) {
					req.setAttribute("materials", materialService.list());
					req.setAttribute("stores", storeChoices(user));
					req.setAttribute("list", service.list(scope, user.getStoreId(), user.getRegion()));
					forward(req, resp, "/secure/stockAdjust.jsp");
					return;
				}
				req.setAttribute("materials", materialService.list());
				req.setAttribute("stores",storeChoices(user));
				// 区域/门店筛选：仅 ALL 范围（老板/人事/采购）显示双筛选；REGION（区域经理）只有一个区域，仅显示门店筛选
				String filterRegion = null;
				Integer filterStore = null;
				if (scope == Scope.ALL) {
					String pickedRegion = trim(req.getParameter("region"));
					if (pickedRegion != null && !pickedRegion.isEmpty()) {
						filterRegion = pickedRegion;
					}
					req.setAttribute("regions", StoreDao.listRegions(null));
				}
				if (scope == Scope.ALL || scope == Scope.REGION) {
					int picked = parseInt(req.getParameter("store"));
					if (picked > 0) {
						filterStore = picked;
					}
				}
				req.setAttribute("filterRegion", filterRegion);
				req.setAttribute("filterStore", filterStore);
				req.setAttribute("list", service.list(scope, user.getStoreId(), user.getRegion(), filterStore, filterRegion));
	            req.setAttribute("logs", service.logs(scope, user.getStoreId(), user.getRegion(), 20, filterStore, filterRegion));
	            forward(req, resp, "/secure/stockList.jsp");
			}catch (SQLException e) {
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
	        String path = req.getServletPath();
	        if ("/secure/stockList".equals(path)) {
	            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
	            return;
	        }
	        boolean isIn = "/secure/stockIn".equals(path);
	        
	        int storeId = resolveStore(user, req.getParameter("storeId"));
	        int materialId = parseInt(req.getParameter("materialId"));
	        int supplierId = parseInt(req.getParameter("supplierId"));
	        String rawQty = req.getParameter(isIn ? "qty" : "actualQty");
	        BigDecimal qty = parseDecimal(rawQty);
	        String remark = trim(req.getParameter("remark"));

	        try {
	            String err;
	            if (storeId <= 0) {
	                err = "storeId|请选择门店";
	            } else if (isIn) {
	                err = service.stockIn(storeId, materialId, supplierId, qty, user.getId(), remark);
	            } else {
	                err = service.adjust(storeId, materialId, qty, user.getId(), remark);
	            }
	            if (err != null) {
	                String[] parts = err.split("\\|", 2);
	                Scope scope = Scope.of(Role.of(user.getRole()));
	                req.setAttribute("errorField", parts.length > 1 ? parts[0] : null);
	                req.setAttribute("message", parts.length > 1 ? parts[1] : err);
	                req.setAttribute("pickedStoreId", storeId);
	                req.setAttribute("pickedMaterialId", materialId);
	                req.setAttribute("pickedSupplierId", supplierId);
	                req.setAttribute("pickedQty", rawQty);
	                req.setAttribute("remark", remark);
	                req.setAttribute("materials", materialService.list());
	                req.setAttribute("stores", storeChoices(user));
	                try {
	                    req.setAttribute("suppliers", supplierService.listEnabled());
	                } catch (SQLException e) {
	                    throw new ServletException(e);
	                }
	                req.setAttribute("list", service.list(scope, user.getStoreId(), user.getRegion()));
	                req.setAttribute("logs", service.logs(scope, user.getStoreId(), user.getRegion(), 20));
	                req.setAttribute("openForm", isIn ? "in" : "adjust");
	                forward(req, resp, isIn ? "/secure/stockIn.jsp" : "/secure/stockList.jsp");
	                return;
	            }
	            resp.sendRedirect(req.getContextPath() + (isIn ? "/secure/stockIn?ok=1" : "/secure/stockList?ok=1"));
	        } catch (SQLException e) {
	            throw new ServletException(e);
	        }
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

    private List<Store> storeChoices(User user) {
        return StoreService.choices(user);
    }

    private void forward(HttpServletRequest req, HttpServletResponse resp, String jsp)
            throws ServletException, IOException {
        req.getRequestDispatcher(jsp).forward(req, resp);
    }

    private User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute("loginUser");
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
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
}