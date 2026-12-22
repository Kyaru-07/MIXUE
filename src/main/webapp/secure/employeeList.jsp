<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List,java.util.Map,com.mixue.bean.User,com.mixue.bean.Role" %>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>员工管理 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>员工管理</h1>
        <p class="sub">${sessionScope.loginUser.role == 'BOSS' ? '全部门店员工' : (sessionScope.loginUser.role == 'REGION' ? '仅显示本区域的店长' : '仅显示区域经理、采购经理和店长')}</p>
        <div class="msg ok"><%= "1".equals(request.getParameter("msg")) ? "操作成功" : ("2".equals(request.getParameter("msg")) ? "离职成功" : ("3".equals(request.getParameter("msg")) ? "复职成功" : "")) %></div>
        <div class="msg error"><%= request.getAttribute("error") == null ? "" : request.getAttribute("error") %></div>
        <form class="search" method="get" action="${pageContext.request.contextPath}/secure/employeeList">
            <span>关键字</span>
            <input type="text" name="keyword" value="<%= request.getAttribute("keyword") == null ? "" : request.getAttribute("keyword") %>" placeholder="用户名 / 姓名 / 电话">
            <button class="btn" type="submit">查询</button>
            <a class="btn btn-secondary" href="${pageContext.request.contextPath}/secure/employeeEdit">新增员工</a>
        </form>
        <table class="table-users">
            <tr><th>用户名</th><th>姓名</th><th>电话</th><th>角色</th><th>门店</th><th>状态</th><th>离职时间</th><th>操作</th></tr>
<%
    List<User> list = (List<User>) request.getAttribute("list");
    Map<Integer, String> storeNames = (Map<Integer, String>) request.getAttribute("storeNames");
    if (list == null || list.isEmpty()) {
%>
            <tr><td colspan="8" class="empty">暂无员工</td></tr>
<%
    } else {
        for (User u : list) {
            Role r = Role.of(u.getRole());
            String storeName = u.getStoreId() == null ? "" : storeNames.get(u.getStoreId());
            if (storeName == null) {
                storeName = "";
            }
%>
            <tr>
                <td><%= u.getUsername() %></td>
                <td><%= u.getRealName() == null ? "" : u.getRealName() %></td>
                <td><%= u.getPhone() == null ? "" : u.getPhone() %></td>
                <td><%= r == null ? u.getRole() : r.getLabel() %></td>
                <td><%= "REGION".equals(u.getRole()) ? (u.getRegion() == null ? "" : u.getRegion()) : storeName %></td>
                <td><%= u.getStatus() == 1 ? "在职" : "已离职" %></td>
                <td><%= u.getLeaveTime() == null ? "—" : u.getLeaveTime().toString().replace('T', ' ') %></td>
                <td class="ops"><a href="${pageContext.request.contextPath}/secure/employeeEdit?id=<%= u.getId() %>">编辑</a>
<% if (u.getStatus() == 1) { %>
                    <form method="post" action="${pageContext.request.contextPath}/secure/employeeEdit"
                          onsubmit="return confirm('确定给「<%= u.getRealName() == null ? u.getUsername() : u.getRealName() %>」办理离职吗？账号将被停用，数据保留并记录离职时间。');">
                        <input type="hidden" name="action" value="leave">
                        <input type="hidden" name="id" value="<%= u.getId() %>">
                        <button type="submit" class="link-danger">离职</button>
                    </form>
<% } else { %>
                    <form method="post" action="${pageContext.request.contextPath}/secure/employeeEdit"
                          onsubmit="return confirm('确定给「<%= u.getRealName() == null ? u.getUsername() : u.getRealName() %>」办理复职吗？');">
                        <input type="hidden" name="action" value="reinstate">
                        <input type="hidden" name="id" value="<%= u.getId() %>">
                        <button type="submit" class="link-danger">复职</button>
                    </form>
<% } %>
                </td>
            </tr>
<%
        }
    }
%>
        </table>
        <div class="links"><a href="${pageContext.request.contextPath}${sessionScope.loginUser.role=='BOSS'?'/secure/dashboard.jsp':'/secure/home.jsp'}">返回首页</a></div>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
