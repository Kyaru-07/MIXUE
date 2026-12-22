<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>${empty editing.id?'新增原料':'编辑原料'} - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="card">
    <h1>${empty editing.id?'新增原料':'编辑原料'}</h1>
    <p class="sub">原料名称、单位、单价与库存预警线</p>

    <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

    <form method="post" action="${ctx}/secure/material/edit">
        <input type="hidden" name="id" value="${editing.id}">
        <div class="row">
            <label for="name">名称</label>
            <input id="name" name="name" value="${editing.name}">
            <span class="hint ${errorField=='name'?'error':''}">${errorField=='name'?message:''}</span>
        </div>
        <div class="row">
            <label for="unit">单位</label>
            <input id="unit" name="unit" value="${editing.unit}" placeholder="kg / L / 个">
            <span class="hint ${errorField=='unit'?'error':''}">${errorField=='unit'?message:''}</span>
        </div>
        <div class="row">
            <label for="unitPrice">单价</label>
            <input id="unitPrice" name="unitPrice" value="${editing.unitPrice}">
            <span class="hint ${errorField=='unitPrice'?'error':''}">${errorField=='unitPrice'?message:''}</span>
        </div>
        <div class="row">
            <label for="warnQty">预警线</label>
            <input id="warnQty" name="warnQty" value="${editing.warnQty}">
            <span class="hint ${errorField=='warnQty'?'error':''}">${errorField=='warnQty'?message:''}</span>
        </div>
        <div class="row">
            <label for="status">状态</label>
            <input id="status" name="status" type="checkbox" value="1" ${empty editing or editing.status==1?'checked':''}>
            <span class="hint">勾选为启用</span>
        </div>
        <div class="actions">
            <button class="btn" type="submit">保存</button>
            <a class="btn btn-secondary" href="${ctx}/secure/material/list">取消</a>
        </div>
    </form>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
