<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>采购商管理 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>采购商管理</h1>
        <p class="sub">采购经理维护原料供应商档案；停用的采购商不再出现在入库选择中</p>

        <form class="search" method="get" action="${ctx}/secure/supplierList">
            <input type="text" name="keyword" value="${keyword}" placeholder="按名称 / 联系人 / 电话搜索">
            <button class="btn" type="submit">查询</button>
            <a class="btn btn-primary" href="${ctx}/secure/supplierEdit">新增采购商</a>
        </form>

        <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>
        <table class="table-users">
            <thead>
                <tr><th>名称</th><th>联系人</th><th>电话</th><th>区域</th><th>地址</th><th>状态</th><th>操作</th></tr>
            </thead>
            <tbody>
                <c:forEach var="s" items="${list}">
                    <tr>
                        <td>${s.name}</td>
                        <td>${s.contact}</td>
                        <td>${s.phone}</td>
                        <td>${s.region}</td>
                        <td>${s.address}</td>
                        <td class="${s.enabled?'':'link-danger'}">${s.enabled?'合作中':'已停用'}</td>
                        <td>
                            <a class="link-edit" href="${ctx}/secure/supplierEdit?id=${s.id}">编辑</a>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty list}">
                    <tr><td colspan="7" class="empty">暂无采购商</td></tr>
                </c:if>
            </tbody>
        </table>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
