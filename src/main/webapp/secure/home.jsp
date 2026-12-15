<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>业务选择</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<div class="card">
	<h1>业务选择（店长 / 店员）</h1>
	<p class="sub">${sessionScope.loginUser.realName}，欢迎回来（待建）</p>
	<div class="actions">
		<a class="btn" href="${pageContext.request.contextPath}/logout">退出登录</a>
	</div>
</div>
</body>
</html>
