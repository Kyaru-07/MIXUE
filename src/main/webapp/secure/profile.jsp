<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.mixue.bean.Role,com.mixue.bean.User,com.mixue.bean.Store,com.mixue.service.StoreService" %>
<%
    User me = (User) session.getAttribute("loginUser");
    Role meRole = me == null ? null : Role.of(me.getRole());
    String meScope = "";
    if (me != null && meRole != null) {
        if (meRole == Role.REGION) {
            meScope = me.getRegion() == null ? "" : me.getRegion();
        } else if (meRole == Role.STORE) {
            Store meStore = me.getStoreId() == null ? null : StoreService.findById(me.getStoreId());
            meScope = meStore == null ? "" : meStore.getName();
        }
    }
%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>个人信息 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page">
    <div class="card">
        <h1>个人信息</h1>
        <p class="sub">用户名：<%= me == null ? "" : me.getUsername() %></p>
        <p class="sub">姓名：<%= me == null ? "" : me.getRealName() %></p>
        <p class="sub">职务：<%= meRole == null ? "" : meRole.getLabel() %><%= meScope.isEmpty() ? "" : " · " + meScope %></p>
    </div>

    <div class="actions">
        <a class="btn" href="${pageContext.request.contextPath}/secure/profile?tab=username">修改用户名</a>
        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/secure/profile?tab=password">修改密码</a>
    </div>

    <div class="links">
        <a href="${pageContext.request.contextPath}${sessionScope.loginUser.role=='BOSS'?'/secure/dashboard.jsp':'/secure/home.jsp'}">返回首页</a>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
