<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ page import="com.mixue.bean.Role,com.mixue.bean.Perm,com.mixue.bean.User" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%
    User su = (User) session.getAttribute("loginUser");
    Role sr = su == null ? null : Role.of(su.getRole());
    boolean canMaterial = sr != null && sr.can(Perm.MATERIAL_VIEW);
    boolean canIn = sr != null && sr.can(Perm.STOCK_IN);
    boolean canAdjust = sr != null && sr.can(Perm.STOCK_ADJUST);
    boolean canMaterialWrite = sr == Role.BOSS || sr == Role.REGION;
    boolean canFilter = sr == Role.BOSS || sr == Role.REGION;
%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>原料与库存 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>原料与库存</h1>
        <p class="sub">库存低于预警线标红；入库/调整在同一个事务里改库存并写流水；原料档案只维护主数据</p>

        <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>
        <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

<% if (canFilter) { %>
        <form class="search" method="get" action="${ctx}/secure/stockList">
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

<% if (canIn) { %>
        <h2 style="margin-top:24px">原料入库</h2>
        <details class="panel" ${openForm=='in'?'open':''}>
            <summary>填写入库单</summary>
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
                </div>
            </form>
        </details>
<% } %>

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

<% if (canMaterial) { %>
        <h2 style="margin-top:24px">原料档案</h2>
        <table class="table-users">
            <thead>
                <tr><th>ID</th><th>名称</th><th>单位</th><th>单价</th><th>预警线</th><th>状态</th><% if (canMaterialWrite) { %><th>操作</th><% } %></tr>
            </thead>
            <tbody>
                <c:forEach var="m" items="${materials}">
                    <tr>
                        <td>${m.id}</td>
                        <td>${m.name}</td>
                        <td>${m.unit}</td>
                        <td>${m.unitPrice}</td>
                        <td>${m.warnQty}</td>
                        <td>${m.enabled?'启用':'停用'}</td>
<% if (canMaterialWrite) { %>
                        <td class="ops"><a href="${ctx}/secure/stockList?mid=${m.id}">编辑</a></td>
<% } %>
                    </tr>
                </c:forEach>
                <c:if test="${empty materials}">
                    <tr><td colspan="7" class="empty">暂无原料</td></tr>
                </c:if>
            </tbody>
        </table>

<% if (canMaterialWrite) { %>
        <details class="panel" ${(openForm=='material' or not empty editing)?'open':''}>
            <summary>${empty editing ? '新增原料' : '编辑原料'}</summary>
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
                    <a class="btn btn-secondary" href="${ctx}/secure/stockList">取消</a>
                </div>
            </form>
        </details>
<% } %>
<% } %>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
