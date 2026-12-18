# B 方 D2 开发指南（12/16）：原料 + 商品（完整可跑）

> 读者：B（李文欣）。分支 `feat/stock`。今天把「原料档案」和「商品档案」两个模块从 DAO 空壳填成能跑的页面。
> 交付：`MaterialDao`、`ProductDao` 填实现；新增 `MaterialService`、`ProductService`、`MaterialServlet`、`ProductServlet`；新增 `materialList.jsp`、`productList.jsp`、`productEdit.jsp`。
> 不碰：`web.xml`、`style.css`、`AuthFilter`、`LoginServlet`、公共 JSP 片段、`sql/mixue.sql`（都归 A）。

---

## 0. 开工前先修 D1 的三处命名（5 分钟）

D1 提交的 Bean 里 getter 写成了下划线（`getUnit_price()`、`getStore_id()`）。JavaBean 约定必须是驼峰：JSP 的 EL（`${m.unitPrice}`）、`ResultSet` 映射都按 `getXxx` 找属性，下划线版在页面取不到值。今天写 JSP 前先改掉，否则页面全是空列：

| 文件 | 改成 |
|---|---|
| `Material.java` | 字段 `unit_price`→`unitPrice`、`warn_qty`→`warnQty`；getter/setter `getUnitPrice/setUnitPrice`、`getWarnQty/setWarnQty`；`isEnable()` 改成 `isEnabled()` |
| `Sale.java` | `getStoreId/setStoreId`、`getProductId/setProductId`、`getStaffId/setStaffId`、`getCreatedAt/setCreatedAt`（参数名用驼峰） |
| `StockLog.java` | 字段 `change_qty`→`changeQty`；getter/setter `getChangeQty/setChangeQty`、`getStoreId`、`getMaterialId`、`getOperatorId`、`getCreatedAt`；`refId` 类型 `int` → `Integer`（`stock_log.ref_id` 可空），`getRefId` 返回 `Integer` |

改完先跑一次编译，退出码 0 再往下：

```bash
javac -encoding UTF-8 -d /tmp/mixue-check \
  -cp ~/.m2/repository/jakarta/servlet/jakarta.servlet-api/6.0.0/jakarta.servlet-api-6.0.0.jar \
  $(find src/main/java -name '*.java')
```

> 后面所有代码都按驼峰版 Bean 写（`getUnitPrice`、`getWarnQty`）。

---

## 先把 D2 要学的东西讲明白

D2 是第一次把「数据库 → 页面」整条链打通，每个模块五层：

```
浏览器点菜单 /secure/material/list
  → AuthFilter（A 的：查权限码）
  → MaterialServlet.doGet（取当前用户，调 Service，把 list 放进 request，转发 JSP）
  → MaterialService.list()（业务层：校验 + 调 DAO）
  → MaterialDao.list()（JDBC：Connection → PreparedStatement → ResultSet → Bean）
  → materialList.jsp（EL 把 list 渲染成表格）
```

每个模块都回答三个问题：

1. **DAO 怎么写**：`DBUtil.getConnection()` 拿连接（try-with-resources 自动关），`?` 占位符防注入，`rs.getXxx("列名")` 转成 Bean。列表用 `List`，详情可能为空就用 `rs.next() ? map(rs) : null`。
2. **Service 放什么**：D2 的校验（非空、不能为负）。校验失败返回 `"字段名|提示"` 这种字符串，Servlet 拆开放到 `requestScope.errorField/message`，JSP 在对应输入框右边的 `.hint` 里显示——这就是 `login.jsp` 已经在用的那套错误展示。
3. **Servlet 放什么**：取 session 用户（`session.getAttribute("loginUser")`，契约第 1 节）→ 解析参数 → 调 Service → 成功 `sendRedirect`，失败 `forward` 回原 JSP 保留用户输入（PRG 模式，刷新不会重复提交）。

还有一个约定：**提交/改状态这类写操作也需要权限码**。`/secure/product/edit` 归在 `PRODUCT_VIEW` 下；原料的编辑在 A 的 `AuthFilter` 里没有单独权限码，放在同一路由 `/secure/material/list` 的 POST 上，靠 `MATERIAL_VIEW` 拦。`CONTRACT.md` 的路由表已经这样定了，不要新增路径。

---

## 1. 第一步：把 `MaterialDao` 的空壳填成实现

路径 `src/main/java/com/mixue/dao/MaterialDao.java`。先看 `list` 怎么从表里读：

```java
package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Material;

/**
 * material 表访问。原料是全局档案（没有 store_id），不按数据范围过滤。
 */
public class MaterialDao {

	public List<Material> list() throws SQLException {
		String sql = "SELECT id, name, unit, unit_price, warn_qty, status FROM material ORDER BY id";
		List<Material> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				rows.add(map(rs));
			}
		}
		return rows;
	}

	public Material findById(int id) throws SQLException {
		String sql = "SELECT id, name, unit, unit_price, warn_qty, status FROM material WHERE id = ?";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? map(rs) : null;
			}
		}
	}

	public void insert(Material m) throws SQLException {
		String sql = "INSERT INTO material (name, unit, unit_price, warn_qty, status) VALUES (?, ?, ?, ?, ?)";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, m.getName());
			ps.setString(2, m.getUnit());
			ps.setBigDecimal(3, m.getUnitPrice());
			ps.setBigDecimal(4, m.getWarnQty());
			ps.setInt(5, m.getStatus());
			ps.executeUpdate();
		}
	}

	public void update(Material m) throws SQLException {
		String sql = "UPDATE material SET name = ?, unit = ?, unit_price = ?, warn_qty = ?, status = ? WHERE id = ?";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, m.getName());
			ps.setString(2, m.getUnit());
			ps.setBigDecimal(3, m.getUnitPrice());
			ps.setBigDecimal(4, m.getWarnQty());
			ps.setInt(5, m.getStatus());
			ps.setInt(6, m.getId());
			ps.executeUpdate();
		}
	}

	private Material map(ResultSet rs) throws SQLException {
		Material m = new Material();
		m.setId(rs.getInt("id"));
		m.setName(rs.getString("name"));
		m.setUnit(rs.getString("unit"));
		m.setUnitPrice(rs.getBigDecimal("unit_price"));
		m.setWarnQty(rs.getBigDecimal("warn_qty"));
		m.setStatus(rs.getInt("status"));
		return m;
	}
}
```

学三个点：
- `try (Connection conn = ...; PreparedStatement ps = ...; ResultSet rs = ...)` 关连接不用写 finally。
- SQL 里是列名 `unit_price`，Bean 里是属性 `unitPrice`，读的时候用 `rs.getBigDecimal("unit_price")` 取列、`m.setUnitPrice(...)` 存属性，两边名字不一样是正常的。
- `map(ResultSet)` 抽成私有方法：`list` 和 `findById` 共用，后面 `StockDao` 也会这么写。

## 2. 第二步：填 `ProductDao`（同样的套路，四列）

路径 `src/main/java/com/mixue/dao/ProductDao.java`：

```java
package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Product;

/**
 * product 表访问。
 */
public class ProductDao {

	public List<Product> listAll() throws SQLException {
		String sql = "SELECT id, name, price, status FROM product ORDER BY id";
		List<Product> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				rows.add(map(rs));
			}
		}
		return rows;
	}

	public Product findById(int id) throws SQLException {
		String sql = "SELECT id, name, price, status FROM product WHERE id = ?";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? map(rs) : null;
			}
		}
	}

	public void insert(Product p) throws SQLException {
		String sql = "INSERT INTO product (name, price, status) VALUES (?, ?, ?)";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, p.getName());
			ps.setBigDecimal(2, p.getPrice());
			ps.setInt(3, p.getStatus());
			ps.executeUpdate();
		}
	}

	public void update(Product p) throws SQLException {
		String sql = "UPDATE product SET name = ?, price = ?, status = ? WHERE id = ?";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, p.getName());
			ps.setBigDecimal(2, p.getPrice());
			ps.setInt(3, p.getStatus());
			ps.setInt(4, p.getId());
			ps.executeUpdate();
		}
	}

	private Product map(ResultSet rs) throws SQLException {
		Product p = new Product();
		p.setId(rs.getInt("id"));
		p.setName(rs.getString("name"));
		p.setPrice(rs.getBigDecimal("price"));
		p.setStatus(rs.getInt("status"));
		return p;
	}
}
```

写完这两个 DAO 先编译一次。**还没写 Service/Servlet 前，可以先写个临时 `main` 验证 SQL**（验证完删掉，别提交）：或者等第 3 步写完 Service 后通过页面连库验证。

## 3. 第三步：写 `MaterialService` 和 `ProductService`

路径 `src/main/java/com/mixue/service/`。Service 负责「校验 + 决定插入还是更新」——`save` 里 `id > 0` 就 `update`，否则 `insert`。

`MaterialService.java`：

```java
package com.mixue.service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Material;
import com.mixue.dao.MaterialDao;

/**
 * 原料档案业务：校验 + 调 DAO。
 * 校验失败返回 "字段|提示"，成功返回 null（字段名与页面输入框 id 对应）。
 */
public class MaterialService {

	private final MaterialDao dao = new MaterialDao();

	public List<Material> list() throws SQLException {
		return dao.list();
	}

	public Material findById(int id) throws SQLException {
		return dao.findById(id);
	}

	public String save(Material m) throws SQLException {
		String err = validate(m);
		if (err != null) {
			return err;
		}
		if (m.getId() > 0) {
			dao.update(m);
		} else {
			dao.insert(m);
		}
		return null;
	}

	private String validate(Material m) {
		if (m.getName() == null || m.getName().isBlank()) {
			return "name|原料名称不能为空";
		}
		if (m.getUnit() == null || m.getUnit().isBlank()) {
			return "unit|单位不能为空";
		}
		BigDecimal price = m.getUnitPrice();
		if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
			return "unitPrice|单价不能为负数";
		}
		BigDecimal warn = m.getWarnQty();
		if (warn == null || warn.compareTo(BigDecimal.ZERO) < 0) {
			return "warnQty|预警线不能为负数";
		}
		return null;
	}
}
```

`ProductService.java`：

```java
package com.mixue.service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Product;
import com.mixue.dao.ProductDao;

/**
 * 商品档案业务：校验 + 调 DAO。
 * 校验失败返回 "字段|提示"，成功返回 null。
 */
public class ProductService {

	private final ProductDao dao = new ProductDao();

	public List<Product> listAll() throws SQLException {
		return dao.listAll();
	}

	public Product findById(int id) throws SQLException {
		return dao.findById(id);
	}

	public String save(Product p) throws SQLException {
		if (p.getName() == null || p.getName().isBlank()) {
			return "name|商品名称不能为空";
		}
		BigDecimal price = p.getPrice();
		if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
			return "price|售价不能为负数";
		}
		if (p.getId() > 0) {
			dao.update(p);
		} else {
			dao.insert(p);
		}
		return null;
	}
}
```

校验为什么在 Service 不在 Servlet：Servlet 只管「从 HTTP 取参数」，校验是业务规则，以后别的地方（比如驾驶舱应急改数据）调用 Service 也能复用。校验失败返回字符串而不是抛异常，是因为要给页面的输入框定位 `errorField`。

## 4. 第四步：`MaterialServlet`（列表 + 新增/修改同一页）

路径 `src/main/java/com/mixue/servlet/MaterialServlet.java`。映射 `/secure/material/list`（契约表里就是这个路径，不要改），GET 显示列表和编辑表单，POST 提交表单。

```java
package com.mixue.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Material;
import com.mixue.bean.User;
import com.mixue.service.MaterialService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 原料档案：列表 + 新增/修改（同一页面内表单）。
 * 路由 /secure/material/list，权限码 MATERIAL_VIEW。
 */
@WebServlet("/secure/material/list")
public class MaterialServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private final MaterialService service = new MaterialService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		User user = currentUser(req);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		try {
			List<Material> list = service.list();
			req.setAttribute("list", list);
			Material editing = null;
			String id = req.getParameter("edit");
			if (id != null && !id.isBlank()) {
				editing = service.findById(Integer.parseInt(id));
			}
			req.setAttribute("editing", editing);
			req.getRequestDispatcher("/secure/materialList.jsp").forward(req, resp);
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		User user = currentUser(req);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		Material m = new Material();
		String id = req.getParameter("id");
		if (id != null && !id.isBlank()) {
			m.setId(Integer.parseInt(id));
		}
		m.setName(trim(req.getParameter("name")));
		m.setUnit(trim(req.getParameter("unit")));
		m.setUnitPrice(parseDecimal(req.getParameter("unitPrice")));
		m.setWarnQty(parseDecimal(req.getParameter("warnQty")));
		m.setStatus("1".equals(req.getParameter("status")) ? 1 : 0);
		try {
			String err = service.save(m);
			if (err != null) {
				String[] parts = err.split("\\|", 2);
				req.setAttribute("errorField", parts[0]);
				req.setAttribute("message", parts.length > 1 ? parts[1] : err);
				req.setAttribute("editing", m);
				req.setAttribute("list", service.list());
				req.getRequestDispatcher("/secure/materialList.jsp").forward(req, resp);
				return;
			}
			resp.sendRedirect(req.getContextPath() + "/secure/material/list?ok=1");
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	private User currentUser(HttpServletRequest req) {
		HttpSession session = req.getSession(false);
		return session == null ? null : (User) session.getAttribute("loginUser");
	}

	private static String trim(String s) {
		return s == null ? null : s.trim();
	}

	private static BigDecimal parseDecimal(String s) {
		if (s == null || s.isBlank()) {
			return null;
		}
		try {
			return new BigDecimal(s.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
```

要点：
- **取用户**按契约：`session.getAttribute("loginUser")`。`AuthFilter` 会先拦 `/secure/*`，这里的 null 判断只是保险（比如 A 还没上过滤器时也能跑）。
- **原料不需要 Scope**：`material` 是全局档案（没有 `store_id` 列），所以 `list()` 无参，Servlet 里也不传 `scope/storeId/region`；真正按门店区分的是 `stock`（`StockDao.listByScope`，D3 做）。
- `parseDecimal` 把「没填/填了 abc」转成 `null`，交给 Service 报「不能为负数」；要更精确的提示可以拆成两个返回，D2 不用做。
- 成功后 `sendRedirect`（PRG），刷新页面不会重复提交；失败时 `forward` 回 JSP，用户刚填的内容还在 `editing` 里。

## 5. 第五步：`ProductServlet`（列表 + 单独编辑页）

商品有两个路由：列表 `/secure/product/list`，编辑 `/secure/product/edit`（「新增」也用 edit 页，`id` 为空就是新增）。`@WebServlet` 用 `urlPatterns` 一次映射两个：

```java
package com.mixue.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Product;
import com.mixue.bean.Scope;
import com.mixue.bean.Role;
import com.mixue.bean.User;
import com.mixue.service.ProductService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 商品档案：列表 /secure/product/list，编辑页 /secure/product/edit。
 * 权限码 PRODUCT_VIEW。
 */
@WebServlet(urlPatterns = {"/secure/product/list", "/secure/product/edit"})
public class ProductServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private final ProductService service = new ProductService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		User user = currentUser(req);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		String path = req.getServletPath();
		try {
			if ("/secure/product/edit".equals(path)) {
				String id = req.getParameter("id");
				if (id != null && !id.isBlank()) {
					req.setAttribute("product", service.findById(Integer.parseInt(id)));
				}
				req.getRequestDispatcher("/secure/productEdit.jsp").forward(req, resp);
				return;
			}
			List<Product> list = service.listAll();
			req.setAttribute("list", list);
			req.getRequestDispatcher("/secure/productList.jsp").forward(req, resp);
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		User user = currentUser(req);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		Product p = new Product();
		String id = req.getParameter("id");
		if (id != null && !id.isBlank()) {
			p.setId(Integer.parseInt(id));
		}
		p.setName(trim(req.getParameter("name")));
		p.setPrice(parseDecimal(req.getParameter("price")));
		p.setStatus("1".equals(req.getParameter("status")) ? 1 : 0);
		try {
			String err = service.save(p);
			if (err != null) {
				String[] parts = err.split("\\|", 2);
				req.setAttribute("errorField", parts[0]);
				req.setAttribute("message", parts.length > 1 ? parts[1] : err);
				req.setAttribute("product", p);
				req.getRequestDispatcher("/secure/productEdit.jsp").forward(req, resp);
				return;
			}
			resp.sendRedirect(req.getContextPath() + "/secure/product/list?ok=1");
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	private User currentUser(HttpServletRequest req) {
		HttpSession session = req.getSession(false);
		return session == null ? null : (User) session.getAttribute("loginUser");
	}

	private static String trim(String s) {
		return s == null ? null : s.trim();
	}

	private static BigDecimal parseDecimal(String s) {
		if (s == null || s.isBlank()) {
			return null;
		}
		try {
			return new BigDecimal(s.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
```

注意这里 `req.getServletPath()` 区分两个路由；POST 只来自 edit 页，所以统一处理。写完两个 Servlet 再编译一次。

## 6. 第六步：三个 JSP

路径 `src/main/webapp/secure/`。都只依赖 `style.css` 里已有的类（`card`、`page-wide`、`msg`、`topbar`、`table-users`、`btn`、`row`、`hint`、`empty`），**不写新 CSS**。`pageContext.request.contextPath` 简写成 `${ctx}`。页面顶部先不放公共片段（A 的 `header.jspf` 还没提交），自己写一行 `.topbar`。

### 6.1 `materialList.jsp`（列表 + 内联新增/编辑表单）

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>原料档案 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<div class="card page-wide">
	<div class="topbar">
		<span class="who">${sessionScope.loginUser.realName}<span>${sessionScope.loginUser.role}</span></span>
		<span><a href="${ctx}/secure/home.jsp">返回首页</a><a href="${ctx}/logout">退出登录</a></span>
	</div>

	<h1>原料档案</h1>
	<p class="sub">原料名称、单位、单价与库存预警线</p>

	<div class="msg ok">${param.ok=='1'?'保存成功':''}</div>
	<div class="msg error">${not empty message and empty errorField ? message : ''}</div>

	<table class="table-users">
		<thead>
			<tr><th>ID</th><th>名称</th><th>单位</th><th>单价</th><th>预警线</th><th>状态</th><th>操作</th></tr>
		</thead>
		<tbody>
			<c:forEach var="m" items="${list}">
				<tr>
					<td>${m.id}</td>
					<td>${m.name}</td>
					<td>${m.unit}</td>
					<td>${m.unitPrice}</td>
					<td>${m.warnQty}</td>
					<td>${m.enabled?'启用':'停用'}</td>
					<td class="ops"><a href="${ctx}/secure/material/list?edit=${m.id}">编辑</a></td>
				</tr>
			</c:forEach>
			<c:if test="${empty list}">
				<tr><td colspan="7" class="empty">暂无原料</td></tr>
			</c:if>
		</tbody>
	</table>

	<h2 style="margin-top:24px">${empty editing ? '新增原料' : '编辑原料'}</h2>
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
			<a class="btn btn-secondary" href="${ctx}/secure/material/list">取消</a>
		</div>
	</form>
</div>
</body>
</html>
```

EL 学习点：
- `${m.unitPrice}` 对应 `getUnitPrice()`（改完命名后的 Bean）；${m.enabled} 对应 `isEnabled()`，EL 会把 `isXxx` 认成属性 `xxx`。
- `${empty editing}` 在新增时为 true，编辑时为 false。
- `${errorField=='name'?message:''}` 把 Service 返回的错误显示在对应输入框右边的 `.hint` 里，与 `login.jsp` 的展示方式一致。

### 6.2 `productList.jsp`

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>商品档案 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<div class="card page-wide">
	<div class="topbar">
		<span class="who">${sessionScope.loginUser.realName}<span>${sessionScope.loginUser.role}</span></span>
		<span><a href="${ctx}/secure/home.jsp">返回首页</a><a href="${ctx}/logout">退出登录</a></span>
	</div>

	<h1>商品档案</h1>
	<p class="sub">商品只维护名称与售价，配方不在此维护</p>

	<div class="msg ok">${param.ok=='1'?'保存成功':''}</div>

	<div class="search">
		<a class="btn" href="${ctx}/secure/product/edit">新增商品</a>
	</div>

	<table class="table-users">
		<thead>
			<tr><th>ID</th><th>名称</th><th>售价</th><th>状态</th><th>操作</th></tr>
		</thead>
		<tbody>
			<c:forEach var="p" items="${list}">
				<tr>
					<td>${p.id}</td>
					<td>${p.name}</td>
					<td>${p.price}</td>
					<td>${p.enabled?'上架':'下架'}</td>
					<td class="ops"><a href="${ctx}/secure/product/edit?id=${p.id}">编辑</a></td>
				</tr>
			</c:forEach>
			<c:if test="${empty list}">
				<tr><td colspan="5" class="empty">暂无商品</td></tr>
			</c:if>
		</tbody>
	</table>
</div>
</body>
</html>
```

### 6.3 `productEdit.jsp`（新增和编辑共用）

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>${empty product.id?'新增商品':'编辑商品'} - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<div class="card">
	<h1>${empty product.id?'新增商品':'编辑商品'}</h1>
	<p class="sub">修改后点击保存返回商品列表</p>

	<div class="msg error">${not empty message and empty errorField ? message : ''}</div>

	<form method="post" action="${ctx}/secure/product/edit">
		<input type="hidden" name="id" value="${product.id}">
		<div class="row">
			<label for="name">名称</label>
			<input id="name" name="name" value="${product.name}">
			<span class="hint ${errorField=='name'?'error':''}">${errorField=='name'?message:''}</span>
		</div>
		<div class="row">
			<label for="price">售价</label>
			<input id="price" name="price" value="${product.price}">
			<span class="hint ${errorField=='price'?'error':''}">${errorField=='price'?message:''}</span>
		</div>
		<div class="row">
			<label for="status">状态</label>
			<input id="status" name="status" type="checkbox" value="1" ${empty product or product.status==1?'checked':''}>
			<span class="hint">勾选为上架</span>
		</div>
		<div class="actions">
			<button class="btn" type="submit">保存</button>
			<a class="btn btn-secondary" href="${ctx}/secure/product/list">取消</a>
		</div>
	</form>
</div>
</body>
</html>
```

> JSTL 依赖：Tomcat 11 的 `jakarta.tags.core` 需要工程里有 `jakarta.servlet.jsp.jstl` 的 jar（A 的实验二工程如果没带，先在 Eclipse 的 Build Path 里加）。如果不想引 JSTL，也可以把 `<c:forEach>` 换成 scriptlet 循环；本项目统一用 JSTL，先确认一下。

## 7. 第七步：跑起来验证

先把 `META-INF/context.xml.example` 复制成 `META-INF/context.xml` 填数据库连接（`.gitignore` 已忽略），然后 Eclipse 里 Run on Server。

| 测试 | 操作 | 期望 |
|---|---|---|
| 原料列表 | 店长/老板登录 → 点菜单「原料档案」（或直接访问 `/secure/material/list`） | 6 条原料，单价、预警线显示正常，不是空白 |
| 新增原料 | 填名称/单位/单价/预警线 → 保存 | 列表多一行，`?ok=1` 显示「保存成功」 |
| 校验错误 | 名称留空 → 保存 | 输入框右边红字「原料名称不能为空」，刚填的其它字段还在 |
| 编辑原料 | 点某行「编辑」→ 改单价 → 保存 | 列表该行更新 |
| 商品列表 | `/secure/product/list` | 4 个商品：珍珠奶茶 8.00、波霸奶茶 8.00、柠檬水 4.00、圣代 6.00 |
| 新增/编辑商品 | 新增一个商品 → 回列表 → 编辑它 | 正常保存 |
| 权限 | 店员登录 → 菜单看不到原料/商品（A 的入口裁剪）→ 手输 `/secure/material/list` | A 的 AuthFilter 返回 403；如果 A 的过滤器还没合并，至少确认 B 的页面按角色渲染不报错 |

最后编译一次，检查 `git status` 只包含你的文件：

```bash
javac -encoding UTF-8 -d /tmp/mixue-check \
  -cp ~/.m2/repository/jakarta/servlet/jakarta.servlet-api/6.0.0/jakarta.servlet-api-6.0.0.jar \
  $(find src/main/java -name '*.java')

git add docs/B-D2开发指南.md src/main/java/com/mixue/bean src/main/java/com/mixue/dao \
        src/main/java/com/mixue/service src/main/java/com/mixue/servlet \
        src/main/webapp/secure
git commit -m "feat(material,product): 原料与商品档案完整实现"
git push -u origin feat/stock
```

---

## 8. 今天结束前

- 原料、商品两个模块能增、能改、能列出；校验错误显示在输入框右侧。
- 不要碰库存（D3）和出品（D4）。`StockDao`、`SaleDao`、`ReportDao` 保持空壳。
- 如果 A 的 `AuthFilter` 或 `LoginServlet` 已经合到 `main`，先 `git fetch origin && git rebase origin/main` 再验证一遍整条链。
