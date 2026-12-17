<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>403 无权限</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<div class="card">
    <h1>403 无权限</h1>
    <p class="sub">
        当前角色没有访问该功能的权限
        ${empty requestScope.deniedPerm ? '' : '（需要：'}
        ${requestScope.deniedPerm}
        ${empty requestScope.deniedPerm ? '' : '）'}
    </p>
    <div class="actions">
        <a class="btn btn-secondary" href="javascript:history.back()">返回上一页</a>
       <a class="btn" href="${pageContext.request.contextPath}${sessionScope.loginUser.role=='BOSS'||
       sessionScope.loginUser.role=='REGION'?'/secure/dashboard.jsp':'/secure/home.jsp'}">回到首页</a>
    </div>
</div>
</body>
</html>