<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List,com.mixue.bean.Store" %>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>门店维护 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>门店维护</h1>
        <p class="sub">${sessionScope.loginUser.role == 'REGION' ? '仅显示本区域的门店' : '显示全部门店'}</p>
        <div class="msg ok">${requestScope.saved ? '保存成功' : ''}</div>
        <form class="search" method="get" action="${pageContext.request.contextPath}/secure/storeList">
            <span>关键字</span>
            <input type="text" name="keyword" value="<%= request.getAttribute("keyword") %>" placeholder="编码 / 名称 / 区域">
            <button class="btn" type="submit">查询</button>
            <a class="btn btn-secondary" href="${pageContext.request.contextPath}/secure/storeEdit">新增门店</a>
        </form>
        <table class="table-users">
            <tr><th>编码</th><th>名称</th><th>区域</th><th>地址</th><th>电话</th><th>状态</th><th>操作</th></tr>
<%
        List<Store> list = (List<Store>) request.getAttribute("list");
        if (list == null || list.isEmpty()) {
%>
            <tr><td colspan="7" class="empty">暂无门店</td></tr>
<%
        } else {
            for (Store s : list) {
%>
            <tr>
                <td><%= s.getCode() %></td>
                <td><%= s.getName() %></td>
                <td><%= s.getRegion() %></td>
                <td><%= s.getAddress() == null ? "" : s.getAddress() %></td>
                <td><%= s.getPhone() == null ? "" : s.getPhone() %></td>
                <td><%= s.getStatus() == 1 ? "营业中" : "已停用" %></td>
                <td class="ops"><a href="${pageContext.request.contextPath}/secure/storeEdit?id=<%= s.getId() %>">编辑</a></td>
            </tr>
<%
            }
        }
%>
        </table>
        <div class="links"><a href="${pageContext.request.contextPath}${sessionScope.loginUser.role=='BOSS'
        	||sessionScope.loginUser.role=='REGION'?'/secure/dashboard.jsp':'/secure/home.jsp'}">返回首页</a></div>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
