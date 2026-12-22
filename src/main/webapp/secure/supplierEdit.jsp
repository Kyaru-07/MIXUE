<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>${empty supplier.id||supplier.id==0?'新增供应商':'编辑供应商'} - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page">
    <div class="card">
        <h1>${empty supplier.id||supplier.id==0?'新增供应商':'编辑供应商'}</h1>
        <div class="msg error">${message}</div>

        <form id="supplierForm" method="post" action="${ctx}/secure/supplierEdit">
            <input type="hidden" name="id" value="${supplier.id}">

            <div class="row">
                <label>供应商名称</label>
                <div class="field">
                    <input type="text" id="name" name="name" value="${supplier.name}" maxlength="50">
                    <span class="hint" id="nameHint"></span>
                    <span class="hint ${errorField=='name'?'error':''}">${errorField=='name'?message:''}</span>
                </div>
            </div>
            <div class="row">
                <label>联系人</label>
                <div class="field">
                    <input type="text" id="contact" name="contact" value="${supplier.contact}" maxlength="30">
                    <span class="hint" id="contactHint"></span>
                    <span class="hint ${errorField=='contact'?'error':''}">${errorField=='contact'?message:''}</span>
                </div>
            </div>
            <div class="row">
                <label>电话</label>
                <div class="field">
                    <input type="text" id="phone" name="phone" value="${supplier.phone}" maxlength="20">
                    <span class="hint" id="phoneHint"></span>
                    <span class="hint ${errorField=='phone'?'error':''}">${errorField=='phone'?message:''}</span>
                </div>
            </div>
            <div class="row">
                <label>区域</label>
                <div class="field">
                    <input type="text" id="region" name="region" value="${supplier.region}" maxlength="30">
                    <span class="hint" id="regionHint"></span>
                    <span class="hint ${errorField=='region'?'error':''}">${errorField=='region'?message:''}</span>
                </div>
            </div>
            <div class="row">
                <label>地址</label>
                <div class="field">
                    <input type="text" id="address" name="address" value="${supplier.address}" maxlength="100">
                    <span class="hint" id="addressHint"></span>
                    <span class="hint ${errorField=='address'?'error':''}">${errorField=='address'?message:''}</span>
                </div>
            </div>
            <div class="row">
                <label>状态</label>
                <div class="field">
                    <select name="status">
                        <option value="1" ${supplier.status==1?'selected':''}>合作中</option>
                        <option value="0" ${supplier.status==0?'selected':''}>已停用</option>
                    </select>
                </div>
            </div>
            <div class="row">
                <label>备注</label>
                <div class="field">
                    <input type="text" id="remark" name="remark" value="${supplier.remark}" maxlength="100">
                    <span class="hint" id="remarkHint"></span>
                    <span class="hint ${errorField=='remark'?'error':''}">${errorField=='remark'?message:''}</span>
                </div>
            </div>

            <div class="actions">
                <button class="btn btn-primary" type="submit">保存</button>
                <a class="btn btn-secondary" href="${ctx}/secure/supplierList">返回列表</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
<script type="text/javascript" src="${pageContext.request.contextPath}/js/validate.js"></script>
</body>
</html>
