<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>销售流水 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>${sessionScope.loginUser.role=='STAFF'?'我的记录':'销售流水'}</h1>
        <p class="sub">店员只看自己的记录；店长看本店；区域经理看本区；老板看全司</p>

        <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>

        <table class="table-users">
            <thead>
                <tr><th>时间</th><th>门店</th><th>商品</th><th>数量</th><th>金额</th><th>操作人</th></tr>
            </thead>
            <tbody>
                <c:forEach var="x" items="${list}">
                    <tr>
                        <td>${x.createdAt}</td>
                        <td>${x.storeName}</td>
                        <td>${x.productName}</td>
                        <td>${x.qty}</td>
                        <td>${x.amount}</td>
                        <td>${x.staffName}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty list}">
                    <tr><td colspan="6" class="empty">暂无记录</td></tr>
                </c:if>
            </tbody>
        </table>

        <div class="actions">
            <a class="btn" href="${ctx}/secure/saleAdd">出品录入</a>
        </div>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>