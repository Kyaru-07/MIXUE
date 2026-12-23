<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
<title>修改密码</title>
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<%
	com.mixue.bean.User loginUser = (com.mixue.bean.User) session.getAttribute("loginUser");
	boolean mustChange = loginUser != null && loginUser.getMustChangePwd() == 1;
%>
<div>
	<div class="card">
		<h1><%= mustChange ? "首次登录：请修改初始密码" : "修改密码" %></h1>
		<p class="sub"><%= mustChange ? "新入职首次登陆，请设置自己的新密码。" : "" %>密码规则：至少 8 位，含 2 个字母（1 个大写、1 个小写）和 2 个数字</p>
		
		<form id="passwordForm" method="post" action="${pageContext.request.contextPath}/secure/password">
<% if (!mustChange) { %>
			<div class="row">
				<label for="oldPassword">原密码</label>
				<input id="oldPassword" name="oldPassword" type="password">
				<span class="hint ${requestScope.errorField=='oldPassword'?'error':'' }" id="oldPasswordHint">
				${requestScope.errorField=='oldPassword'?requestScope.error: ''} </span>
			</div>
<% } %>
			
			<div class="row" >
				<label for="newPassword">新密码</label>
				<input id="newPassword" name="newPassword" type="password">
				<span class="hint ${requestScope.errorField=='newPassword'?'error':'' }" id="newPasswordHint">
				${requestScope.errorField=='newPassword'?requestScope.error: ''} </span>
			</div>
			
			<div class="row">
				<label for="confirmPassword">确认密码</label>
				<input id="confirmPassword" name="confirmPassword" type="password">
				<span class="hint ${requestScope.errorField=='confirmPassword'?'error':'' }" id="confirmPasswordHint">
				${requestScope.errorField=='confirmPassword'?requestScope.error: ''} </span>
			</div>
			<div class="msg ok msg-plain">${requestScope.ok}</div>
			<div class="msg error msg-plain">${empty requestScope.errorField?requestScope.error:''}</div>
			<div class="actions">
				<button class="btn" type="submit">确 认 修 改</button>
<% if (!mustChange) { %>
				<a class="btn btn-secondary"
					href="${pageContext.request.contextPath}/secure/home.jsp">返回</a>
<% } %>
			</div>
		</form>
	</div>
</div>
<script type="text/javascript" src="${pageContext.request.contextPath}/js/validate.js"></script>
<script type="text/javascript" src="${pageContext.request.contextPath}/js/passwordCheck.js"></script>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
