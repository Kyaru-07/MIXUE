<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>商品档案 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<div class="card page-wide">
    <div class="topbar">
        <span class="who">${sessionScope.loginUser.realName}<span>${sessionScope.loginUser.role}</span></span>
        <span><a href="${ctx}/secure/home.jsp">返回首页</a><a href="${ctx}/logout">退出登录</a></span>
    </div>

    <h1>商品档案</h1>
    <p class="sub">商品只维护名称与售价，配方不在此维护</p>

    <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>

    <div class="search">
        <a class="btn" href="${ctx}/secure/product/edit">新增商品</a>
    </div>

    <table class="table-users">
        <thead>
            <tr><th>ID</th><th>名称</th><th>售价</th><th>状态</th><th>操作</th></tr>
        </thead>
        <tbody>
            <c:forEach var="p" items="${list}">
                <tr>
                    <td>${p.id}</td>
                    <td>${p.name}</td>
                    <td>${p.price}</td>
                    <td>${p.enabled?'上架':'下架'}</td>
                    <td class="ops"><a href="${ctx}/secure/product/edit?id=${p.id}">编辑</a></td>
                </tr>
            </c:forEach>
            <c:if test="${empty list}">
                <tr><td colspan="5" class="empty">暂无商品</td></tr>
            </c:if>
        </tbody>
    </table>
</div>
</body>
</html>