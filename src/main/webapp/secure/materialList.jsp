<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>原料档案 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="card page-wide">

    <h1>原料档案</h1>
    <p class="sub">原料名称、单位、单价与库存预警线</p>

    <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>

    <div class="search">
        <a class="btn" href="${ctx}/secure/material/edit">新增原料</a>
    </div>

    <table class="table-users">
        <thead>
            <tr><th>ID</th><th>名称</th><th>单位</th><th>单价</th><th>预警线</th><th>状态</th><th>操作</th></tr>
        </thead>
        <tbody>
            <c:forEach var="m" items="${list}">
                <tr>
                    <td>${m.id}</td>
                    <td>${m.name}</td>
                    <td>${m.unit}</td>
                    <td>${m.unitPrice}</td>
                    <td>${m.warnQty}</td>
                    <td>${m.enabled?'启用':'停用'}</td>
                    <td class="ops"><a href="${ctx}/secure/material/edit?id=${m.id}">编辑</a></td>
                </tr>
            </c:forEach>
            <c:if test="${empty list}">
                <tr><td colspan="7" class="empty">暂无原料</td></tr>
            </c:if>
        </tbody>
    </table>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
