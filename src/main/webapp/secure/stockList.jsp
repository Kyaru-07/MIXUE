<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ page import="com.mixue.bean.Role,com.mixue.bean.Perm,com.mixue.bean.User,com.mixue.bean.Scope" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%
    User su = (User) session.getAttribute("loginUser");
    Role sr = su == null ? null : Role.of(su.getRole());
    boolean canIn = sr != null && sr.can(Perm.STOCK_IN);
    boolean canAdjust = sr != null && sr.can(Perm.STOCK_ADJUST);
    // 区域筛选：只有能看多个区域的人（ALL 范围：老板/人事/采购）才有；门店筛选：能看多个门店的人（ALL + REGION）
    boolean canFilterRegion = su != null && Scope.of(sr) == Scope.ALL;
    boolean canFilterStore = canFilterRegion || sr == Role.REGION;
%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>库存管理 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>库存管理</h1>
        <p class="sub">库存低于预警线标红；调整在同一个事务里改库存并写流水</p>

        <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>
        <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

<% if (canFilterStore) { %>
        <form class="search" method="get" action="${ctx}/secure/stockList">
<% if (canFilterRegion) { %>
            <span>区域</span>
            <select name="region">
                <option value="">全部区域</option>
                <c:forEach var="r" items="${regions}">
                    <option value="${r}" ${filterRegion==r?'selected':''}>${r}</option>
                </c:forEach>
            </select>
<% } %>
            <span>门店</span>
            <select name="store">
                <option value="">全部门店</option>
                <c:forEach var="s" items="${stores}">
                    <option value="${s.id}" ${filterStore==s.id?'selected':''}>${s.name}</option>
                </c:forEach>
            </select>
            <button class="btn" type="submit">筛选</button>
        </form>
<% } %>
<% if (canIn) { %>
        <div class="actions">
            <a class="btn btn-secondary" href="${ctx}/secure/stockIn">原料入库</a>
        </div>
<% } %>

        <h2>库存</h2>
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

<% if (canAdjust) { %>
        <h2 style="margin-top:24px">库存调整</h2>
        <details class="panel" ${openForm=='adjust'?'open':''}>
            <summary>填写实际数量（盘点 / 报损）</summary>
            <form method="post" action="${ctx}/secure/stockAdjust">
                <div class="row">
                    <label for="adjStoreId">门店</label>
                    <select id="adjStoreId" name="storeId">
                        <c:forEach var="s" items="${stores}">
                            <option value="${s.id}" ${pickedStoreId==s.id?'selected':''}>${s.name}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="row">
                    <label for="adjMaterialId">原料</label>
                    <select id="adjMaterialId" name="materialId">
                        <c:forEach var="m" items="${materials}">
                            <option value="${m.id}" ${pickedMaterialId==m.id?'selected':''}>${m.name}（${m.unit}）</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="row">
                    <label for="actualQty">实际数量</label>
                    <input id="actualQty" name="actualQty" value="${pickedQty}">
                    <span class="hint ${errorField=='actualQty'?'error':''}">${errorField=='actualQty'?message:''}</span>
                </div>
                <div class="row">
                    <label for="adjRemark">备注</label>
                    <input id="adjRemark" name="remark" value="${remark}" placeholder="可选，例如：盘点差异">
                    <span class="hint">可选</span>
                </div>
                <div class="actions">
                    <button class="btn" type="submit">提交调整</button>
                </div>
            </form>
        </details>
<% } %>

        <h2 style="margin-top:24px">最近流水</h2>
        <table class="table-users">
            <thead>
                <tr><th>时间</th><th>门店</th><th>原料</th><th>类型</th><th>变动</th><th>供应商</th><th>备注</th></tr>
            </thead>
            <tbody>
                <c:forEach var="g" items="${logs}">
                    <tr>
                        <td>${g.createdAt}</td>
                        <td>${g.storeName}</td>
                        <td>${g.materialName}</td>
                        <td>${g.type=='IN'?'入库':(g.type=='OUT'?'出品扣料':'库存调整')}</td>
                        <td>${g.changeQty}</td>
                        <td>${g.type=='IN'?(empty g.supplierName?'-':g.supplierName):'-'} </td>
                        <td>${g.remark}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty logs}">
                    <tr><td colspan="7" class="empty">暂无流水</td></tr>
                </c:if>
            </tbody>
        </table>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
