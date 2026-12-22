<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List,com.mixue.bean.Role,com.mixue.bean.User,com.mixue.util.MenuItem" %>
<%
    User me = (User) session.getAttribute("loginUser");
    Role myRole = me == null ? null : Role.of(me.getRole());
    if (myRole != null && myRole.isDashboardHome()) {
        response.sendRedirect(request.getContextPath() + "/secure/dashboard.jsp");
        return;
    }
    List<MenuItem> items = MenuItem.forRole(myRole);
%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>首页</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>首页</h1>
        <p class="sub"><%= me == null ? "" : me.getRealName() %>（<%= myRole == null ? "" : myRole.getLabel() %>），请选择要办理的业务</p>
        <div class="actions">
<% for (MenuItem m : items) { %>
            <a class="btn btn-secondary" href="${pageContext.request.contextPath}<%= m.getPath() %>"><%= m.getLabel() %></a>
<% } %>
        </div>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>