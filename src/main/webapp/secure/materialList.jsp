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
<div class="card page-wide">
    <div class="topbar">
        <span class="who">${sessionScope.loginUser.realName}<span>${sessionScope.loginUser.role}</span></span>
        <span><a href="${ctx}/secure/home.jsp">返回首页</a><a href="${ctx}/logout">退出登录</a></span>
    </div>

    <h1>原料档案</h1>
    <p class="sub">原料名称、单位、单价与库存预警线</p>

    <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>
    <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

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
                    <td class="ops"><a href="${ctx}/secure/material/list?edit=${m.id}">编辑</a></td>
                </tr>
            </c:forEach>
            <c:if test="${empty list}">
                <tr><td colspan="7" class="empty">暂无原料</td></tr>
            </c:if>
        </tbody>
    </table>

    <h2 style="margin-top:24px">${empty editing ? '新增原料' : '编辑原料'}</h2>
    <form method="post" action="${ctx}/secure/material/list">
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
</body>
</html>