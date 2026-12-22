<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>出品录入 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page">
    <div class="card">
        <h1>出品录入</h1>
        <p class="sub">金额 = 数量 × 商品售价，由服务端计算（不信任页面）</p>

        <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>
        <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

        <form method="post" action="${ctx}/secure/saleAdd">
            <div class="row">
                <label for="storeId">门店</label>
                <c:choose>
                    <c:when test="${storeLocked}">
                        <span id="storeId">${storeName}</span>
                        <input type="hidden" name="storeId" value="${stores[0].id}">
                    </c:when>
                    <c:otherwise>
                        <select id="storeId" name="storeId">
                            <c:forEach var="s" items="${stores}">
                                <option value="${s.id}" ${pickedStoreId==s.id?'selected':''}>${s.name}</option>
                            </c:forEach>
                        </select>
                    </c:otherwise>
                </c:choose>
                <span class="hint ${errorField=='storeId'?'error':''}">${errorField=='storeId'?message:''}</span>
            </div>
            <div class="row">
                <label for="productId">商品</label>
                <select id="productId" name="productId">
                    <c:forEach var="p" items="${products}">
                        <option value="${p.id}" ${pickedProductId==p.id?'selected':''}>${p.name}（¥${p.price}）</option>
                    </c:forEach>
                </select>
                <span class="hint ${errorField=='productId'?'error':''}">${errorField=='productId'?message:''}</span>
            </div>
            <div class="row">
                <label for="qty">数量</label>
                <input id="qty" name="qty" value="${pickedQty}">
                <span class="hint ${errorField=='qty'?'error':''}">${errorField=='qty'?message:''}</span>
            </div>
            <div class="actions">
                <button class="btn" type="submit">提交出品</button>
                <c:if test="${canViewList}">
                    <a class="btn btn-secondary" href="${ctx}/secure/saleList">查看记录</a>
                </c:if>
            </div>
        </form>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>