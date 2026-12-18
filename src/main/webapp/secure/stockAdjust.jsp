<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>库存调整 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>库存调整</h1>
        <p class="sub">盘点/报损合并：填「实际数量」，差额 = 实际 − 系统，写入 ADJUST 流水</p>

        <div class="msg ok">${param.ok=='1'?'保存成功':''}</div>
        <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

        <table class="table-users">
            <thead>
                <tr><th>门店</th><th>原料</th><th>单位</th><th>当前库存</th><th>预警线</th><th>状态</th></tr>
            </thead>
            <tbody>
                <c:forEach var="v" items="${list}">
                    <tr>
                        <td>${v.storeName}</td>
                        <td>${v.materialName}</td>
                        <td>${v.unit}</td>
                        <td>${v.qty}</td>
                        <td>${v.warnQty}</td>
                        <td>${v.warning?'低于预警':'正常'}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty list}">
                    <tr><td colspan="6" class="empty">暂无库存数据</td></tr>
                </c:if>
            </tbody>
        </table>

        <h2 style="margin-top:24px">填写实际数量</h2>
        <form method="post" action="${ctx}/secure/stockAdjust">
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
                <label for="actualQty">实际数量</label>
                <input id="actualQty" name="actualQty" value="${pickedQty}">
                <span class="hint ${errorField=='actualQty'?'error':''}">${errorField=='actualQty'?message:''}</span>
            </div>
            <div class="row">
                <label for="remark">备注</label>
                <input id="remark" name="remark" value="${remark}" placeholder="可选，例如：盘点差异">
                <span class="hint">可选</span>
            </div>
            <div class="actions">
                <button class="btn" type="submit">提交调整</button>
                <a class="btn btn-secondary" href="${ctx}/secure/stockList">取消</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>