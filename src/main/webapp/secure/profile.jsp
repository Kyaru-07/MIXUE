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
        <p class="sub">用户名：<%= me == null ? "" : me.getUsername() %> ｜ 姓名：<%= me == null ? "" : me.getRealName() %> ｜ 职务：<%= meRole == null ? "" : meRole.getLabel() %><%= meScope.isEmpty() ? "" : " · " + meScope %></p>
    </div>

    <div class="card">
        <h1>修改用户名</h1>
        <p class="sub">用户名规则：至少 8 位，含 2 个字母（1 个大写、1 个小写）和 2 个数字，只能包含字母、数字、下划线</p>
        <div class="msg ok">${requestScope.usernameOk}</div>
        <form method="post" action="${pageContext.request.contextPath}/secure/profile">
            <input type="hidden" name="action" value="username">
            <div class="row">
                <label for="newUsername">新用户名</label>
                <input id="newUsername" name="newUsername" type="text" value="${requestScope.newUsername}">
                <span class="hint ${not empty requestScope.usernameError?'error':''}" id="newUsernameHint">${requestScope.usernameError}</span>
            </div>
            <div class="actions">
                <button class="btn" type="submit">修改用户名</button>
            </div>
        </form>
    </div>

    <div class="card">
        <h1>修改密码</h1>
        <p class="sub">密码规则：至少 8 位，含 2 个字母（1 个大写、1 个小写）和 2 个数字</p>
        <div class="msg ok">${requestScope.ok}</div>
        <div class="msg error">${empty requestScope.errorField?requestScope.error:''}</div>
        <form method="post" action="${pageContext.request.contextPath}/secure/profile">
            <input type="hidden" name="action" value="password">
<% if (me == null || me.getMustChangePwd() != 1) { %>
            <div class="row">
                <label for="oldPassword">原密码</label>
                <input id="oldPassword" name="oldPassword" type="password">
                <span class="hint ${requestScope.errorField=='oldPassword'?'error':''}" id="oldPasswordHint">${requestScope.errorField=='oldPassword'?requestScope.error:''}</span>
            </div>
<% } %>
            <div class="row">
                <label for="newPassword">新密码</label>
                <input id="newPassword" name="newPassword" type="password">
                <span class="hint ${requestScope.errorField=='newPassword'?'error':''}" id="newPasswordHint">${requestScope.errorField=='newPassword'?requestScope.error:''}</span>
            </div>
            <div class="row">
                <label for="confirmPassword">确认密码</label>
                <input id="confirmPassword" name="confirmPassword" type="password">
                <span class="hint ${requestScope.errorField=='confirmPassword'?'error':''}" id="confirmPasswordHint">${requestScope.errorField=='confirmPassword'?requestScope.error:''}</span>
            </div>
            <div class="actions">
                <button class="btn" type="submit">修改密码</button>
            </div>
        </form>
    </div>

    <div class="links">
        <a href="${pageContext.request.contextPath}${sessionScope.loginUser.role=='BOSS'?'/secure/dashboard.jsp':'/secure/home.jsp'}">返回首页</a>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
