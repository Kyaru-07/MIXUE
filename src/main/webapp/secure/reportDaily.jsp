<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>营业报表 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
	<div class="card">
		<h1>营业报表</h1>
		<p class="sub">统计区间：${from} ~ ${to}（${spanLabel}）；老板看全司，区域经理看本区（口径由登录人决定）</p>

		<form class="search" method="get" action="${ctx}/secure/reportDaily">
			<select name="span" onchange="this.form.submit()">
				<option value="today" ${span=='today'?'selected':''}>当天</option>
				<option value="7" ${span=='7'?'selected':''}>近 7 天</option>
				<option value="30" ${span=='30'?'selected':''}>近 30 天</option>
			</select>
		</form>

		<table class="table-users">
			<thead>
				<tr><th>营业额</th><th>杯数</th><th>客单价</th></tr>
			</thead>
			<tbody>
				<tr>
					<td>¥${kpi.amount}</td>
					<td>${kpi.cups}</td>
					<td>¥${kpi.avgPrice}</td>
				</tr>
			</tbody>
		</table>

		<h2 style="margin-top:24px">商品排行</h2>
		<table class="table-users">
			<thead>
				<tr><th>商品</th><th>杯数</th><th>金额</th></tr>
			</thead>
			<tbody>
				<c:forEach var="r" items="${productRank}">
					<tr>
						<td>${r.productName}</td>
						<td>${r.cups}</td>
						<td>¥${r.amount}</td>
					</tr>
				</c:forEach>
				<c:if test="${empty productRank}">
					<tr><td colspan="3" class="empty">该区间暂无销售</td></tr>
				</c:if>
			</tbody>
		</table>
	</div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>