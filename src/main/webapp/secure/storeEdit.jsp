<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.mixue.bean.Store" %>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<%
    Store s = (Store) request.getAttribute("store");
    boolean isNew = (s == null || s.getId() == 0);
    boolean isRegion = "REGION".equals(session.getAttribute("loginUser") instanceof User ? ((User) session.getAttribute("loginUser")).getRole() : "");
%>
<div class="page page-wide">
    <div class="card">
        <h1><%= isNew ? "新增门店" : "编辑门店" %></h1>
        <div class="msg error"><%= request.getAttribute("error") == null ? "" : request.getAttribute("error") %></div>
        <form method="post" action="${pageContext.request.contextPath}/secure/storeEdit">
            <input type="hidden" name="id" value="<%= isNew ? 0 : s.getId() %>">
            <div class="row"><label>编码</label><input type="text" name="code" maxlength="20" value="<%= s == null || s.getCode() == null ? "" : s.getCode() %>" required></div>
            <div class="row"><label>名称</label><input type="text" name="name" maxlength="50" value="<%= s == null || s.getName() == null ? "" : s.getName() %>" required></div>
            <div class="row"><label>区域</label><input type="text" name="region" maxlength="30" value="<%= isRegion ? (session.getAttribute("loginUser") instanceof User ? ((User) session.getAttribute("loginUser")).getRegion() : "") : (s == null || s.getRegion() == null ? "" : s.getRegion()) %>" <%= isRegion ? "readonly" : "" %> required></div>
            <div class="row"><label>地址</label><input type="text" name="address" maxlength="120" value="<%= s == null || s.getAddress() == null ? "" : s.getAddress() %>"></div>
            <div class="row"><label>电话</label><input type="text" name="phone" maxlength="20" value="<%= s == null || s.getPhone() == null ? "" : s.getPhone() %>"></div>
            <div class="row"><label>状态</label>
                <select name="status">
                    <option value="1" <%= s == null || s.getStatus() == 1 ? "selected" : "" %>>营业中</option>
                    <option value="0" <%= s != null && s.getStatus() == 0 ? "selected" : "" %>>已停用</option>
                </select>
            </div>
            <div class="actions">
                <button class="btn" type="submit">保存</button>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/secure/storeList">返回列表</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>