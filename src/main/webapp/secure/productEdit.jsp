<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>${empty product.id?'新增商品':'编辑商品'} - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<div class="card">
    <h1>${empty product.id?'新增商品':'编辑商品'}</h1>
    <p class="sub">修改后点击保存返回商品列表</p>

    <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

    <form method="post" action="${ctx}/secure/product/edit">
        <input type="hidden" name="id" value="${product.id}">
        <div class="row">
            <label for="name">名称</label>
            <input id="name" name="name" value="${product.name}">
            <span class="hint ${errorField=='name'?'error':''}">${errorField=='name'?message:''}</span>
        </div>
        <div class="row">
            <label for="price">售价</label>
            <input id="price" name="price" value="${product.price}">
            <span class="hint ${errorField=='price'?'error':''}">${errorField=='price'?message:''}</span>
        </div>
        <div class="row">
            <label for="status">状态</label>
            <input id="status" name="status" type="checkbox" value="1" ${empty product or product.status==1?'checked':''}>
            <span class="hint">勾选为上架</span>
        </div>
        <div class="actions">
            <button class="btn" type="submit">保存</button>
            <a class="btn btn-secondary" href="${ctx}/secure/product/list">取消</a>
        </div>
    </form>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>