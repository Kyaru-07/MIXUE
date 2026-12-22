package com.mixue.servlet;


import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Role;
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

@WebServlet(urlPatterns= {"/secure/employeeList","/secure/employeeEdit","/secure/checkUsername","/secure/employeeLeaveRecords"})
public class EmployeeServlet extends HttpServlet {
	private static final long serialVersionUID=1L;
	
	@Override
	protected void doGet(HttpServletRequest req,HttpServletResponse resp)
			throws ServletException,IOException{
        User operator = (User) req.getSession().getAttribute(LoginFilter.LOGIN_USER);
        if ("/secure/checkUsername".equals(req.getServletPath())) {
            // AJAX 失焦查重：返回纯文本，"ok" 表示可用
            resp.setContentType("text/plain; charset=UTF-8");
            String username = req.getParameter("username");
            String id = req.getParameter("id");
            Integer excludeId = null;
            if (id != null && !id.trim().isEmpty()) {
                try {
                    excludeId = Integer.parseInt(id.trim());
                } catch (NumberFormatException ignored) {
                }
            }
            if (username == null || username.trim().isEmpty()) {
                resp.getWriter().write("ok");
                return;
            }
            boolean exists = UserService.usernameExists(username.trim(), excludeId);
            resp.getWriter().write(exists ? "该用户名已被注册" : "ok");
            return;
        }
        if ("/secure/employeeLeaveRecords".equals(req.getServletPath())) {
            String id = req.getParameter("id");
            int uid = 0;
            if (id != null && !id.trim().isEmpty()) {
                try {
                    uid = Integer.parseInt(id.trim());
                } catch (NumberFormatException ignored) {
                }
            }
            User target = uid > 0 ? UserService.get(operator, uid) : null;
            if (target == null) {
                resp.sendRedirect(req.getContextPath() + "/secure/employeeList");
                return;
            }
            req.setAttribute("employee", target);
            req.setAttribute("records", UserService.leaveRecords(operator, uid));
            req.setAttribute("storeNames", StoreService.storeNames());
            req.getRequestDispatcher("/secure/employeeLeaveRecords.jsp").forward(req, resp);
            return;
        }
        if ("/secure/employeeList".equals(req.getServletPath())) {
            String keyword = req.getParameter("keyword");
            req.setAttribute("keyword", keyword == null ? "" : keyword.trim());
            req.setAttribute("list", UserService.list(operator, keyword));
            req.setAttribute("storeNames", StoreService.storeNames());
            req.getRequestDispatcher("/secure/employeeList.jsp").forward(req, resp);
            return;
        }
        String id = req.getParameter("id");
        if (id != null && !id.trim().isEmpty()) {
            int uid;
            try {
                uid = Integer.parseInt(id.trim());
            } catch (NumberFormatException e) {
                resp.sendRedirect(req.getContextPath() + "/secure/employeeList");
                return;
            }
            User target = UserService.get(operator, uid);
            if (target == null) {
                resp.sendRedirect(req.getContextPath() + "/secure/employeeList");
                return;
            }
            req.setAttribute("employee", target);
        }
        req.setAttribute("roles", UserService.assignableRoles(operator));
        req.setAttribute("stores", storesFor(operator));
        req.getRequestDispatcher("/secure/employeeEdit.jsp").forward(req, resp);
	}
	

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User operator = (User) req.getSession().getAttribute(LoginFilter.LOGIN_USER);
        int uid = 0;
        String id = req.getParameter("id");
        if (id != null && !id.trim().isEmpty()) {
            try {
                uid = Integer.parseInt(id.trim());
            } catch (NumberFormatException e) {
                uid = 0;
            }
        }
        if ("leave".equals(req.getParameter("action"))) {
            String error = UserService.leave(operator, uid);
            if (error != null) {
                showList(req, resp, operator, error);
                return;
            }
            resp.sendRedirect(req.getContextPath() + "/secure/employeeList?msg=2");
            return;
        }
        if ("reinstate".equals(req.getParameter("action"))) {
            String error = UserService.reinstate(operator, uid);
            if (error != null) {
                showList(req, resp, operator, error);
                return;
            }
            resp.sendRedirect(req.getContextPath() + "/secure/employeeList?msg=3");
            return;
        }
        if ("reset".equals(req.getParameter("action"))) {
            String error = UserService.resetPassword(operator, uid);
            if (error != null) {
                fail(req, resp, operator, uid, error, null);
                return;
            }
            resp.sendRedirect(req.getContextPath() + "/secure/employeeList?msg=1");
            return;
        }
        User form = new User();
        form.setId(uid);
        form.setUsername(req.getParameter("username"));
        form.setRealName(req.getParameter("realName"));
        form.setPhone(req.getParameter("phone"));
        form.setRole(req.getParameter("role"));
        form.setRegion(req.getParameter("region"));
        String storeId = req.getParameter("storeId");
        if (storeId != null && !storeId.trim().isEmpty()) {
            try {
                form.setStoreId(Integer.parseInt(storeId.trim()));
            } catch (NumberFormatException e) {
                form.setStoreId(null);
            }
        }
        form.setStatus("0".equals(req.getParameter("status")) ? 0 : 1);

        String error = UserService.save(operator, form);
        if (error != null) {
            fail(req, resp, operator, uid, error, form);
            return;
        }
        resp.sendRedirect(req.getContextPath() + "/secure/employeeList?msg=1");
    }

    /** 删除等操作失败时回到列表页并把原因显示出来 */
    private void showList(HttpServletRequest req, HttpServletResponse resp, User operator, String error)
            throws ServletException, IOException {
        req.setAttribute("keyword", "");
        req.setAttribute("list", UserService.list(operator, ""));
        req.setAttribute("storeNames", StoreService.storeNames());
        req.setAttribute("error", error);
        req.getRequestDispatcher("/secure/employeeList.jsp").forward(req, resp);
    }

    private void fail(HttpServletRequest req, HttpServletResponse resp, User operator,
                      int uid, String error, User form) throws ServletException, IOException {
        if (form == null) {
            form = UserService.get(operator, uid);
        }
        req.setAttribute("error", error);
        req.setAttribute("errorField", fieldOf(error));
        req.setAttribute("employee", form);
        req.setAttribute("roles", UserService.assignableRoles(operator));
        req.setAttribute("stores", storesFor(operator));
        req.getRequestDispatcher("/secure/employeeEdit.jsp").forward(req, resp);
    }
    
    private static String fieldOf(String error) {
    	if(error==null)
    		return null;
    	if (error.contains("权限")) 
    		return null;
    	if(error.contains("用户名"))
    		return "username";
    	if (error.contains("姓名")) 
    		return "realName";
        if (error.contains("电话")) 
        	return "phone";
        if (error.contains("区域")) 
        	return "region";
        if (error.contains("门店")) 
        	return "storeId";
        if (error.contains("停用自己"))
        	return "status";
        if (error.contains("角色"))
        	return "role";
        return null;
    }

    private static List<Store> storesFor(User operator) {
        Role r = Role.of(operator.getRole());
        if (r == Role.BOSS || r == Role.REGION || r == Role.HR) {
            return StoreService.list(operator, null);
        }
        List<Store> single = new ArrayList<>();
        if (operator.getStoreId() != null) {
            Store s = StoreService.findById(operator.getStoreId());
            if (s != null) {
                single.add(s);
            }
        }
        return single;
    }
}
