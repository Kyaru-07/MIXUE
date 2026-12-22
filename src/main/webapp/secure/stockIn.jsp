<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>原料入库 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page">
    <div class="card">
        <h1>原料入库</h1>
        <p class="sub">库存 +1 和写流水在同一个事务里；入库必须选择供应商（启用中），门店由下拉选择（老板 / 采购经理）</p>

        <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>
        <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

        <form method="post" action="${ctx}/secure/stockIn">
            <div class="row">
                <label for="storeId">门店</label>
                <select id="storeId" name="storeId">
                    <c:forEach var="s" items="${stores}">
                        <option value="${s.id}" ${pickedStoreId==s.id?'selected':''}>${s.name}</option>
                    </c:forEach>
                </select>
                <span class="hint ${errorField=='storeId'?'error':''}">${errorField=='storeId'?message:''}</span>
            </div>
            <div class="row">
                <label for="materialId">原料</label>
                <select id="materialId" name="materialId">
                    <c:forEach var="m" items="${materials}">
                        <option value="${m.id}" ${pickedMaterialId==m.id?'selected':''}>${m.name}（${m.unit}）</option>
                    </c:forEach>
                </select>
                <span class="hint ${errorField=='materialId'?'error':''}">${errorField=='materialId'?message:''}</span>
            </div>
            <div class="row">
                <label for="supplierId">供应商</label>
                <select id="supplierId" name="supplierId">
                    <option value="">请选择供应商</option>
                    <c:forEach var="sp" items="${suppliers}">
                        <option value="${sp.id}" ${pickedSupplierId==sp.id?'selected':''}>${sp.name}（${sp.region}）</option>
                    </c:forEach>
                </select>
                <span class="hint ${errorField=='supplierId'?'error':''}">${errorField=='supplierId'?message:''}</span>
            </div>
            <div class="row">
                <label for="qty">数量</label>
                <input id="qty" name="qty" value="${pickedQty}">
                <span class="hint ${errorField=='qty'?'error':''}">${errorField=='qty'?message:''}</span>
            </div>
            <div class="row">
                <label for="remark">备注</label>
                <input id="remark" name="remark" value="${remark}" placeholder="可选，例如：采购到货">
                <span class="hint">可选</span>
            </div>
            <div class="actions">
                <button class="btn" type="submit">提交入库</button>
                <a class="btn btn-secondary" href="${ctx}/secure/home.jsp">取消</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>