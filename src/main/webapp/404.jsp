<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>404 页面不存在</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<div class="card">
    <h1>404 页面不存在</h1>
    <p class="sub">你访问的地址不存在，请检查链接是否正确</p>
    <div class="actions">
        <a class="btn btn-secondary" href="javascript:history.back()">返回上一页</a>
        <a class="btn" href="${pageContext.request.contextPath}/">回到登录页</a>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>