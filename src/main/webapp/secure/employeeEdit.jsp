<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List,com.mixue.bean.User,com.mixue.bean.Role,com.mixue.bean.Store" %>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>员工管理 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<%
    User e = (User) request.getAttribute("employee");
    boolean isNew = (e == null || e.getId() == 0);
    List<Role> roles = (List<Role>) request.getAttribute("roles");
    List<Store> stores = (List<Store>) request.getAttribute("stores");
%>
<div class="page page-wide">
    <div class="card">
        <h1><%= isNew ? "新增员工" : "编辑员工" %></h1>
       <div class="msg error"><%= request.getAttribute("errorField") == null && 
       request.getAttribute("error") != null ? request.getAttribute("error") : "" %></div>
        <form method="post" action="${pageContext.request.contextPath}/secure/employeeEdit" novalidate>
            <input type="hidden" name="id" value="<%= isNew ? 0 : e.getId() %>">
            <div class="row"><label>用户名</label>
                <input id="username" type="text" name="username" maxlength="30" value="<%= e == null || 
                e.getUsername() == null ? "" : e.getUsername() %>" <%= isNew ? "" : "readonly" %> required>
                <span class="hint<%= "username".equals(request.getAttribute("errorField")) ? " error" : "" %>" id="usernameHint">
                <%= "username".equals(request.getAttribute("errorField")) ? request.getAttribute("error") : "" %></span>
            </div>
            <div class="row"><label>姓名</label>
                <input type="text" name="realName" maxlength="30" value="<%= e == null || e.getRealName() == null ? "" : e.getRealName() %>" required>
                <span class="hint<%= "realName".equals(request.getAttribute("errorField")) ? " error" : "" %>" id="realNameHint"><%= "realName".equals(request.getAttribute("errorField")) ? request.getAttribute("error") : "" %></span>
            </div>
            <div class="row"><label>电话</label>
                <input type="text" name="phone" maxlength="20" value="<%= e == null || e.getPhone() == null ? "" : e.getPhone() %>">
                <span class="hint<%= "phone".equals(request.getAttribute("errorField")) ? " error" : "" %>" id="phoneHint"><%= "phone".equals(request.getAttribute("errorField")) ? request.getAttribute("error") : "" %></span>
            </div>
            <div class="row"><label>角色</label>
                <select name="role">
<% for (Role r : roles == null ? List.<Role>of() : roles) { %>
                    <option value="<%= r.name() %>" <%= e != null && r.name().equals(e.getRole()) ? "selected" : "" %>><%= r.getLabel() %></option>
<% } %>
                </select>
                <span class="hint<%= "role".equals(request.getAttribute("errorField")) ? " error" : "" %>" id="roleHint"><%= "role".equals(request.getAttribute("errorField")) ? request.getAttribute("error") : "" %></span>
            </div>
            <div class="row" id="rowStore"><label>所属门店</label>
                <select name="storeId">
                    <option value="">请选择所属门店</option>
<% for (Store s : stores == null ? List.<Store>of() : stores) { %>
                    <option value="<%= s.getId() %>" <%= e != null && e.getStoreId() != null && s.getId() == e.getStoreId() ? "selected" : "" %>><%= s.getName() %>（<%= s.getRegion() %>）</option>
<% } %>
                </select>
                <span class="hint<%= "storeId".equals(request.getAttribute("errorField")) ? " error" : "" %>" id="storeIdHint"><%= "storeId".equals(request.getAttribute("errorField")) ? request.getAttribute("error") : "" %></span>
            </div>
            <div class="row" id="rowRegion"><label>区域</label>
                <input type="text" name="region" maxlength="30" value="<%= e == null || e.getRegion() == null ? "" : e.getRegion() %>" placeholder="仅区域经理需要填写">
                <span class="hint<%= "region".equals(request.getAttribute("errorField")) ? " error" : "" %>" id="regionHint"><%= "region".equals(request.getAttribute("errorField")) ? request.getAttribute("error") : "" %></span>
            </div>
            <div class="row"><label>状态</label>
                <select name="status">
                    <option value="1" <%= e == null || e.getStatus() == 1 ? "selected" : "" %>>在职</option>
                    <option value="0" <%= e != null && e.getStatus() == 0 ? "selected" : "" %>>离职（停用）</option>
                </select>
                <span class="hint<%= "status".equals(request.getAttribute("errorField")) ? " error" : "" %>" id="statusHint"><%= "status".equals(request.getAttribute("errorField")) ? request.getAttribute("error") : "" %></span>
            </div>
            <div class="row">
                <span class="hint" style="margin-left:96px">离职（停用）会保留数据并记录离职时间；复职后离职时间清空。</span>
            </div>
<% if (!isNew && e.getLeaveTime() != null) { %>
            <div class="row"><label>离职时间</label>
                <span><%= e.getLeaveTime().toString().replace('T', ' ') %></span>
            </div>
<% } %>
            <div class="actions">
                <button class="btn" type="submit">保存</button>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/secure/employeeList">返回列表</a>
            </div>
        </form>
<% if (!isNew) { %>
        <form method="post" action="${pageContext.request.contextPath}/secure/employeeEdit" onsubmit="return confirm('确认将该员工密码重置为初始密码 Mixue@2026？')">
            <input type="hidden" name="id" value="<%= e.getId() %>">
            <input type="hidden" name="action" value="reset">
            <div class="actions">
                <button class="btn btn-secondary" type="submit">重置密码</button>
            </div>
        </form>
<% } %>
    </div>
</div>
<script type="text/javascript" src="${pageContext.request.contextPath}/js/employeeEdit.js"></script>
<script type="text/javascript" src="${pageContext.request.contextPath}/js/validate.js"></script>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
