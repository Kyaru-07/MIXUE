<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>库存查询 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>库存查询</h1>
        <p class="sub">低于预警线的原料用红字标出；数据按登录人的范围过滤</p>

        <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>

        <table class="table-users">
            <thead>
                <tr><th>门店</th><th>原料</th><th>单位</th><th>库存数量</th><th>预警线</th><th>状态</th></tr>
            </thead>
            <tbody>
                <c:forEach var="v" items="${list}">
                    <tr>
                        <td>${v.storeName}</td>
                        <td>${v.materialName}</td>
                        <td>${v.unit}</td>
                        <td class="${v.warning?'link-danger':''}">${v.qty}</td>
                        <td>${v.warnQty}</td>
                        <td class="${v.warning?'link-danger':''}">${v.warning?'低于预警':'正常'}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty list}">
                    <tr><td colspan="6" class="empty">暂无库存数据</td></tr>
                </c:if>
            </tbody>
        </table>

        <h2 style="margin-top:24px">最近流水</h2>
        <table class="table-users">
            <thead>
                <tr><th>时间</th><th>门店</th><th>原料</th><th>类型</th><th>变动</th><th>备注</th></tr>
            </thead>
            <tbody>
                <c:forEach var="g" items="${logs}">
                    <tr>
                        <td>${g.createdAt}</td>
                        <td>${g.storeName}</td>
                        <td>${g.materialName}</td>
                        <td>${g.type}</td>
                        <td>${g.changeQty}</td>
                        <td>${g.remark}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty logs}">
                    <tr><td colspan="6" class="empty">暂无流水</td></tr>
                </c:if>
            </tbody>
        </table>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>