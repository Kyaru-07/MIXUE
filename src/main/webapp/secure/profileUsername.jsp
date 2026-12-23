<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>修改用户名 - 蜜雪冰城企业管理系统</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page">
    <div class="card">
        <h1>修改用户名</h1>
        <p class="sub">用户名规则：至少 8 位，含 2 个字母（1 个大写、1 个小写）和 2 个数字，只能包含字母、数字、下划线</p>
        <form method="post" action="${pageContext.request.contextPath}/secure/profile">
            <input type="hidden" name="action" value="username">
            <div class="row">
                <label for="newUsername">新用户名</label>
                <input id="newUsername" name="newUsername" type="text" value="${requestScope.newUsername}" data-ctx="${pageContext.request.contextPath}" data-user-id="${sessionScope.loginUser.id}">
                <span class="hint ${not empty requestScope.usernameError?'error':''}" id="newUsernameHint">${requestScope.usernameError}</span>
            </div>
            <div class="msg ok msg-plain">${requestScope.usernameOk}</div>
            <div class="actions">
                <button class="btn" type="submit">保存</button>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/secure/profile">返回个人信息</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
<script src="${pageContext.request.contextPath}/js/validate.js"></script>
<script src="${pageContext.request.contextPath}/js/profileUsernameCheck.js"></script>
</body>
</html>
