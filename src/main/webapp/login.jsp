<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1"> 
<title>蜜雪冰城企业管理系统 - 登录</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<div class="card">
	<h1>蜜雪冰城企业管理系统</h1>
	<p class="sub">请输入账号和密码</p>
	
	<form id="loginForm" method="post"
		action="${pageContext.request.contextPath}/login">
		<input type="hidden" name="from" value="${param.from}">
		<div class="row">
			<label for="username">用户名</label>
			<input id="username" name="username" type="text" 
				value="${param.username}" autocomplete="username" >
			<span class="hint 
				${requestScope.errorField=='username'?'error':'' }" id="usernameHint">
				${requestScope.errorField=='username'?requestScope.message:'' }
				</span>
		</div>
		<div class="row">
			<label for="password">密码</label>
			<input id="password" name="password" type="password"
				autocomplete="current-password">
				<span class="hint 
				${requestScope.errorField=='password'?'error':'' }" id="passwordHint">
				${requestScope.errorField=='password'?requestScope.message:'' }
				</span>
		</div>
		<div class="msg ok msg-plain">${param.logout=='1'?'已安全退出登录':'' }</div>
		<div class="msg error msg-plain">${param.error=='illegal'?'非法访问，请登录' : '' }</div>
		<div class="actions">
			<button class="btn" type="submit">登 录</button>
		</div>
	</form>
</div>
<script type="text/javascript" src="${pageContext.request.contextPath}/js/validate.js"></script>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
