# B 方 D4 开发指南（12/18）：库存调整 + 出品（Sale）+ 只读收口

> 读者：B（李文欣）。分支 `feat/stock`。**开工先 `git fetch origin && git rebase origin/main`**（A 已推 store/employee，之后可能还有新提交）。
> 今天交付三件事：
> 1. **库存调整**（`/secure/stockAdjust`，事务，`ADJUST` 流水）——`StockService.adjust` + `StockServlet` 加路由 + `stockAdjust.jsp`
> 2. **出品**（`/secure/saleAdd` 录入、`/secure/saleList` 流水）——`SaleDao` 填实现、`SaleService`、`SaleServlet`、`saleAdd.jsp`、`saleList.jsp`
> 3. **只读收口**：原料/商品按权限矩阵只读的角色不能写（`MaterialServlet` / `ProductServlet` 加 `canWrite` 守卫）
> 今天**不做**：日报/报表（D5）、驾驶舱接线（D6）。

---

## ⚠️ 抄写前先看：D4 最容易抄漏的 4 个点（12/18 抄写时真踩过）

| # | 点 | 漏了会怎样 |
|---|---|---|
| 1 | `SaleServlet` 必须 `extends HttpServlet`（类声明那行；再补 `@Override`） | `saleAdd` **500 ClassCastException**、`saleList` **404**（Servlet 没注册成功） |
| 2 | `StockServlet.doPost` 要**整体替换成二选一**：`rawQty = getParameter(isIn ? "qty" : "actualQty")`、`else if (isIn) stockIn else adjust(...)`、错误回显 else 走 `stockAdjust.jsp` 且带 `list` | `/secure/stockAdjust` 提交后走的是**入库**分支：显示「原料入库」+「入库数量必须大于0」，`service.adjust` 从未被调、`stock_log` 不增行 |
| 3 | `canWrite` **加完方法还要在两个地方调用**：`MaterialServlet` 的 `doGet ?edit=` 加 `&& canWrite(user)`、`doPost` 开头 403；`ProductServlet` 的 `/secure/product/edit` 分支整个 403、`doPost` 开头 403 | 只加方法不调用 → 店长 POST 原料/商品直接 302 写入成功（越权） |
| 4 | `if (!canWrite(user))` 要放在 `if (user == null)` **之后** | 未登录请求 `user.getRole()` NPE → 500 而不是跳登录页 |

> 第 3 点是「只读收口」的全部意义所在，详见第 5 步；第 2 点的完整代码见第 3 步 `doPost`。

---

## 0. 今天的契约变更（已写进 `CONTRACT.md` 修订记录，别忘同步 A）

| 变更 | 原因 |
|---|---|
| `Sale` 增加 **仅展示**字段 `productName` / `storeName` / `staffName`（`listByScope` 联表带出，`insert` 不写） | 销售流水要显示商品名/店名/操作人 |
| 新增 `/secure/stockAdjust`、`/secure/saleAdd`、`/secure/saleList` 三个路径 | `MenuItem` 和 `AuthFilter` 已经是这三条 |
| 原料档案：老板/区域经理可写，**店长只读**；商品档案：**只有老板可写** | 前期分析 2.2 权限矩阵（MATERIAL_VIEW / PRODUCT_VIEW 只有一个权限点，写操作的「谁可写」由 Servlet 判角色） |

> 「只读」为什么不能只靠 `Perm`：`Perm` 只有 `MATERIAL_VIEW`/`PRODUCT_VIEW`（A 已冻结，不新增权限点）。所以 `AuthFilter` 只管「能不能进这个页面」，**能不能写**在 Servlet 的 `doPost` 里用 `Role` 判。这是当前设计的既定做法，报告里要写清。

---

## 先把 D4 要学的东西讲明白

### 1. 库存调整 = 一趟事务 + 差额流水

```
店长填「实际数量」→ 差额 = 实际 − 系统当前
   BEGIN
     SELECT qty  (dao.findByStoreAndMaterial，用同一连接)
     UPDATE stock SET qty = 实际   (dao.setQty)
     INSERT stock_log(type='ADJUST', change_qty=差额, remark=备注)
   COMMIT
```

- 没有库存记录（`before == null`）→ 回滚 + 返回 `"materialId|本店没有该原料的库存记录"`（不要凭空插一条）。
- 差额可以是负数（报损）或正数（盘盈），所以 `change_qty` 有正负号；**校验「实际数量 ≥ 0」**。
- 和 `stockIn` 一样是 `setAutoCommit(false)` → commit / rollback，finally 恢复 autoCommit 并 close。

### 2. 出品只写一张 `sale` 表（不是事务）

- 前期分析 4.2：出品只记流水，**不扣原料**；所以 `SaleService.create` 不需要 `setAutoCommit(false)`，`SaleDao.insert(Connection conn, Sale sale)` 拿连接直接插即可（签名保留 `Connection`，D1 定的）。
- **金额在服务端算**：`amount = product.price × qty`。**绝对不能**用页面传的 `amount` —— 这就是越权测试第 8 条「把 amount 改大再提交」的答案。
- 商品必须存在且 `status=1`（上架）；`qty` 必须 > 0。
- `staff_id` 用登录人 `user.getId()`（老板/区域经理代录也是记他自己）。

### 3. SELF 的数据范围（这次真的用 staff_id）

| Scope | `sale` 列表过滤 |
|---|---|
| ALL | 无 |
| REGION | `AND s.region = ?` |
| STORE | `AND s.id = ?` |
| SELF | `AND x.staff_id = ?`（绑 `user.getId()`） |

店员进 `/secure/saleList` 只看到自己的记录（页面标题显示「我的记录」）。**`staffFilter` 只在 `Scope.SELF` 时传 `user.getId()`**，其它角色传 `null`。

### 4. 门店归属（写操作都一个模式）

| 角色 | `user.getStoreId()` | 门店取值 |
|---|---|---|
| 店员 / 店长 | 非空 | 固定 `user.getStoreId()`，**忽略页面传的 storeId** |
| 区域经理 / 老板 | null | 从 `<select>` 选，候选来自 `StoreService.list(user, null)`（本区/全部）；不在候选里 → 拒绝 |

这个模式在 `StockServlet` 里已经有 `resolveStore` / `storeChoices`；`SaleServlet` 照抄同样的两个私有方法。

---

## 1. 第一步：`StockService` 加 `adjust`，`StockServlet` 加 `/secure/stockAdjust`

### 1.1 `StockService` 追加 `adjust`（其余不动）

```java
	/**
	 * 库存调整（盘点/报损）：填「实际数量」→ 差额 = 实际 - 系统。
	 * 校验失败返回 "字段|提示"，成功返回 null。
	 * 事务：setQty → insertLog(ADJUST, changeQty=差额, remark=盘点/报损) → commit。
	 */
	public String adjust(int storeId, int materialId, BigDecimal actualQty, int operatorId, String remark)
			throws SQLException {
		if (storeId <= 0) {
			return "storeId|没有可用的门店";
		}
		if (materialId <= 0 || materialDao.findById(materialId) == null) {
			return "materialId|请选择原料";
		}
		if (actualQty == null || actualQty.compareTo(BigDecimal.ZERO) < 0) {
			return "actualQty|实际数量不能为负数";
		}
		Connection conn = DBUtil.getConnection();
		try {
			conn.setAutoCommit(false);
			StockView before = dao.findByStoreAndMaterial(conn, storeId, materialId);
			if (before == null) {
				conn.rollback();
				return "materialId|本店没有该原料的库存记录";
			}
			BigDecimal diff = actualQty.subtract(before.getQty());
			dao.setQty(conn, storeId, materialId, actualQty);

			StockLog log = new StockLog();
			log.setStoreId(storeId);
			log.setMaterialId(materialId);
			log.setChangeQty(diff);
			log.setType("ADJUST");
			log.setRefId(null);
			log.setOperatorId(operatorId);
			log.setRemark(remark == null || remark.isBlank() ? "盘点调整" : remark.trim());
			dao.insertLog(conn, log);

			conn.commit();
			return null;
		} catch (SQLException e) {
			conn.rollback();
			throw e;
		} finally {
			conn.setAutoCommit(true);
			conn.close();
		}
	}
}
```

### 1.2 `StockServlet`：`@WebServlet` 加 `/secure/stockAdjust`，`doGet`/`doPost` 分支

把 `@WebServlet(urlPatterns = {...})` 改成三个路由；`doGet` 加一段 / `doPost` 的 `isIn` 判断改成二选一：

```java
package com.mixue.servlet;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Role;
import com.mixue.bean.Scope;
import com.mixue.bean.Store;
import com.mixue.bean.User;
import com.mixue.service.MaterialService;
import com.mixue.service.StockService;
import com.mixue.service.StoreService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 库存三个路由：
 *   /secure/stockList   STOCK_VIEW    库存查询 + 最近流水
 *   /secure/stockIn     STOCK_IN      入库（事务）
 *   /secure/stockAdjust STOCK_ADJUST  库存调整/盘点（事务）
 * 查询按登录人的 Scope 过滤；写操作的 storeId：店长固定本店，老板/区域经理从下拉选（在范围内）。
 */
@WebServlet(urlPatterns = {"/secure/stockList", "/secure/stockIn", "/secure/stockAdjust"})
public class StockServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private final StockService service = new StockService();
	private final MaterialService materialService = new MaterialService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		User user = currentUser(req);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		Scope scope = Scope.of(Role.of(user.getRole()));
		String path = req.getServletPath();
		try {
			if ("/secure/stockIn".equals(path)) {
				req.setAttribute("materials", materialService.list());
				req.setAttribute("stores", storeChoices(user));
				forward(req, resp, "/secure/stockIn.jsp");
				return;
			}
			if ("/secure/stockAdjust".equals(path)) {
				req.setAttribute("materials", materialService.list());
				req.setAttribute("stores", storeChoices(user));
				req.setAttribute("list", service.list(scope, user.getStoreId(), user.getRegion()));
				forward(req, resp, "/secure/stockAdjust.jsp");
				return;
			}
			req.setAttribute("list", service.list(scope, user.getStoreId(), user.getRegion()));
			req.setAttribute("logs", service.logs(scope, user.getStoreId(), user.getRegion(), 20));
			forward(req, resp, "/secure/stockList.jsp");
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
		String path = req.getServletPath();
		if ("/secure/stockList".equals(path)) {
			resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
			return;
		}
		boolean isIn = "/secure/stockIn".equals(path);

		int storeId = resolveStore(user, req.getParameter("storeId"));
		int materialId = parseInt(req.getParameter("materialId"));
		String rawQty = req.getParameter(isIn ? "qty" : "actualQty");
		BigDecimal qty = parseDecimal(rawQty);
		String remark = trim(req.getParameter("remark"));

		try {
			String err;
			if (storeId <= 0) {
				err = "storeId|请选择门店";
			} else if (isIn) {
				err = service.stockIn(storeId, materialId, qty, user.getId(), remark);
			} else {
				err = service.adjust(storeId, materialId, qty, user.getId(), remark);
			}
			if (err != null) {
				String[] parts = err.split("\\|", 2);
				req.setAttribute("errorField", parts[0]);
				req.setAttribute("message", parts.length > 1 ? parts[1] : err);
				req.setAttribute("pickedStoreId", storeId);
				req.setAttribute("pickedMaterialId", materialId);
				req.setAttribute("pickedQty", rawQty);
				req.setAttribute("remark", remark);
				req.setAttribute("materials", materialService.list());
				req.setAttribute("stores", storeChoices(user));
				if (isIn) {
					forward(req, resp, "/secure/stockIn.jsp");
				} else {
					Scope scope = Scope.of(Role.of(user.getRole()));
					req.setAttribute("list", service.list(scope, user.getStoreId(), user.getRegion()));
					forward(req, resp, "/secure/stockAdjust.jsp");
				}
				return;
			}
			resp.sendRedirect(req.getContextPath() + "/secure/stockList?ok=1");
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	/** 店长/店员固定自己的门店，忽略页面传的 storeId；老板/区域经理从自己范围内的门店里选。 */
	private int resolveStore(User user, String picked) {
		if (user.getStoreId() != null) {
			return user.getStoreId();
		}
		int id = parseInt(picked);
		for (Store s : storeChoices(user)) {
			if (s.getId() == id) {
				return id;
			}
		}
		return 0;
	}

	private List<Store> storeChoices(User user) {
		Role role = Role.of(user.getRole());
		if (role == Role.BOSS || role == Role.REGION) {
			return StoreService.list(user, null);
		}
		List<Store> one = new ArrayList<>();
		if (user.getStoreId() != null) {
			Store s = StoreService.findById(user.getStoreId());
			if (s != null) {
				one.add(s);
			}
		}
		return one;
	}

	private void forward(HttpServletRequest req, HttpServletResponse resp, String jsp)
			throws ServletException, IOException {
		req.getRequestDispatcher(jsp).forward(req, resp);
	}

	private User currentUser(HttpServletRequest req) {
		HttpSession session = req.getSession(false);
		return session == null ? null : (User) session.getAttribute("loginUser");
	}

	private static String trim(String s) {
		return s == null ? null : s.trim();
	}

	private static int parseInt(String s) {
		try {
			return Integer.parseInt(s.trim());
		} catch (Exception e) {
			return 0;
		}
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

（与 D3 版相比只多：三个路由、`/secure/stockAdjust` 的 doGet 分支、`rawQty` 参数在 in 时叫 `qty`、adjust 时叫 `actualQty`、错误回显时 `stockAdjust.jsp` 也要 `list`。）

### 1.3 `stockAdjust.jsp`

```jsp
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
```

---

## 2. 第二步：`Sale` 加展示字段 + `SaleDao` 实现

### 2.1 `Sale` 加三个仅展示字段（契约已登记）

```java
package com.mixue.bean;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Sale {
	private int id;
	private int storeId;
	private int productId;
	private int qty;
	private BigDecimal amount;
	private int staffId;
	private LocalDateTime createdAt;

	// ---- 以下三个字段不是 sale 表的列，只用于查询展示（listByScope 联表带出）----
	private String productName;
	private String storeName;
	private String staffName;
	
	public int getId() {
		return id;
	}
	public void setId(int id) {
		this.id = id;
	}
	public int getStoreId() {
		return storeId;
	}
	public void setStoreId(int storeId) {
		this.storeId = storeId;
	}
	public int getProductId() {
		return productId;
	}
	public void setProductId(int productId) {
		this.productId = productId;
	}
	public int getQty() {
		return qty;
	}
	public void setQty(int qty) {
		this.qty = qty;
	}
	public BigDecimal getAmount() {
		return amount;
	}
	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}
	public int getStaffId() {
		return staffId;
	}
	public void setStaffId(int staffId) {
		this.staffId = staffId;
	}
	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
	
	
	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public String getStoreName() {
		return storeName;
	}

	public void setStoreName(String storeName) {
		this.storeName = storeName;
	}

	public String getStaffName() {
		return staffName;
	}

	public void setStaffName(String staffName) {
		this.staffName = staffName;
	}
}
```

### 2.2 `SaleDao` 填实现（D1 的两个签名不动）

```java
package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Sale;
import com.mixue.bean.Scope;

/**
 * sale 表访问。
 * listByScope：REGION → s.region=?，STORE → s.id=?，SELF → x.staff_id=?，ALL → 无条件。
 * insert：单表插入，不需要事务（前期分析 7.4：出品只写一张 sale 表）。
 */
public class SaleDao {

	public List<Sale> listByScope(Scope scope, Integer storeId, String region, Integer staffId)
			throws SQLException {
		String sql = "SELECT x.id, x.store_id, x.product_id, x.qty, x.amount, x.staff_id, x.created_at,"
				+ " s.name AS store_name, p.name AS product_name, u.real_name AS staff_name"
				+ " FROM sale x"
				+ " JOIN store s ON s.id = x.store_id"
				+ " JOIN product p ON p.id = x.product_id"
				+ " JOIN sys_user u ON u.id = x.staff_id"
				+ " WHERE 1 = 1" + scopeSql(scope)
				+ " ORDER BY x.created_at DESC, x.id DESC";
		List<Sale> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			if (scope == Scope.REGION) {
				ps.setString(1, region);
			} else if (scope == Scope.STORE) {
				ps.setInt(1, storeId);
			} else if (scope == Scope.SELF) {
				ps.setInt(1, staffId);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					rows.add(map(rs));
				}
			}
		}
		return rows;
	}

	public void insert(Connection conn, Sale sale) throws SQLException {
		String sql = "INSERT INTO sale (store_id, product_id, qty, amount, staff_id) VALUES (?, ?, ?, ?, ?)";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, sale.getStoreId());
			ps.setInt(2, sale.getProductId());
			ps.setInt(3, sale.getQty());
			ps.setBigDecimal(4, sale.getAmount());
			ps.setInt(5, sale.getStaffId());
			ps.executeUpdate();
		}
	}

	private String scopeSql(Scope scope) {
		if (scope == Scope.REGION) {
			return " AND s.region = ?";
		}
		if (scope == Scope.STORE) {
			return " AND s.id = ?";
		}
		if (scope == Scope.SELF) {
			return " AND x.staff_id = ?";
		}
		return "";
	}

	private Sale map(ResultSet rs) throws SQLException {
		Sale x = new Sale();
		x.setId(rs.getInt("id"));
		x.setStoreId(rs.getInt("store_id"));
		x.setProductId(rs.getInt("product_id"));
		x.setQty(rs.getInt("qty"));
		x.setAmount(rs.getBigDecimal("amount"));
		x.setStaffId(rs.getInt("staff_id"));
		x.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
		x.setStoreName(rs.getString("store_name"));
		x.setProductName(rs.getString("product_name"));
		x.setStaffName(rs.getString("staff_name"));
		return x;
	}
}
```

要点：
- `listByScope` 四表联查：`sale x ⋈ store s ⋈ product p ⋈ sys_user u`，`s.name AS store_name, p.name AS product_name, u.real_name AS staff_name`。
- `scopeSql(Scope)`：REGION→`AND s.region = ?`，STORE→`AND s.id = ?`，SELF→`AND x.staff_id = ?`，ALL→空。
- 参数只有 1 个，直接 `if/else if` 绑，不用 `bindScope`。
- `insert` 只写 5 个表列（`store_id, product_id, qty, amount, staff_id`），展示字段不写。

---

## 3. 第三步：`SaleService`

```java
package com.mixue.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Product;
import com.mixue.bean.Sale;
import com.mixue.bean.Scope;
import com.mixue.dao.DBUtil;
import com.mixue.dao.SaleDao;

/**
 * 出品业务：只写 sale 一张表（不扣原料，前期分析 4.2）。
 * 金额由服务端按「数量 × 商品售价」算，不信任页面传的 amount —— 越权测试第 8 条。
 */
public class SaleService {

	private final SaleDao dao = new SaleDao();
	private final ProductService productService = new ProductService();

	public List<Sale> list(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
		return dao.listByScope(scope, storeId, region, staffId);
	}

	/**
	 * 出品录入。校验失败返回 "字段|提示"，成功返回 null。
	 *
	 * @param storeId   门店（店长/店员取登录人门店，老板/区域经理取下拉选择，由 Servlet 决定并校验）
	 * @param productId 商品 id
	 * @param qty       数量（必须 > 0）
	 * @param staffId   经手人（登录人 user.id；老板/区域经理代录也算登录人的 id）
	 */
	public String create(int storeId, int productId, int qty, int staffId) throws SQLException {
		if (storeId <= 0) {
			return "storeId|请选择门店";
		}
		if (qty <= 0) {
			return "qty|数量必须大于 0";
		}
		Product p = productService.findById(productId);
		if (p == null || p.getStatus() != 1) {
			return "productId|请选择上架中的商品";
		}
		BigDecimal amount = p.getPrice().multiply(BigDecimal.valueOf(qty));

		Sale sale = new Sale();
		sale.setStoreId(storeId);
		sale.setProductId(productId);
		sale.setQty(qty);
		sale.setAmount(amount);
		sale.setStaffId(staffId);

		try (Connection conn = DBUtil.getConnection()) {
			dao.insert(conn, sale);
		}
		return null;
	}
}
```

要点：
- 校验顺序：门店 → 数量 → 商品（`productService.findById(productId)`，要 `status==1`）。返回 `"字段|提示"`。
- **金额自己算**：`p.getPrice().multiply(BigDecimal.valueOf(qty))`。
- 不需要事务：`try (Connection conn = DBUtil.getConnection()) { dao.insert(conn, sale); }`。

---

## 4. 第四步：`SaleServlet`（两个路由）+ 两个 JSP

### 4.1 `SaleServlet`

```java
package com.mixue.servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Product;
import com.mixue.bean.Role;
import com.mixue.bean.Scope;
import com.mixue.bean.Store;
import com.mixue.bean.User;
import com.mixue.service.ProductService;
import com.mixue.service.SaleService;
import com.mixue.service.StoreService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * /secure/saleAdd  出品录入（SALE_CREATE）
 * /secure/saleList 销售流水 / 我的记录（SALE_CREATE）
 *
 * 店员（Scope.SELF）：记录只显示本人的，门店固定登录人门店；
 * 店长（STORE）：本店流水，门店固定登录人门店；
 * 区域经理（REGION）/ 老板（ALL）：可按范围看，代录时可从下拉选门店。
 */
@WebServlet(urlPatterns = {"/secure/saleAdd", "/secure/saleList"})
public class SaleServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private final SaleService saleService = new SaleService();
	private final ProductService productService = new ProductService();

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		User user = currentUser(req);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		Scope scope = Scope.of(Role.of(user.getRole()));
		try {
			if ("/secure/saleAdd".equals(req.getServletPath())) {
				req.setAttribute("products", enabledProducts());
				req.setAttribute("stores", storeChoices(user));
				req.getRequestDispatcher("/secure/saleAdd.jsp").forward(req, resp);
				return;
			}
			// saleList：SELF 只查本人（staffId 传 user.getId()），其它范围传 null
			Integer staffFilter = scope == Scope.SELF ? user.getId() : null;
			req.setAttribute("list", saleService.list(scope, user.getStoreId(), user.getRegion(), staffFilter));
			req.getRequestDispatcher("/secure/saleList.jsp").forward(req, resp);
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
		if (!"/secure/saleAdd".equals(req.getServletPath())) {
			resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
			return;
		}
		int storeId = resolveStore(user, req.getParameter("storeId"));
		int productId = parseInt(req.getParameter("productId"));
		int qty = parseInt(req.getParameter("qty"));
		String rawQty = req.getParameter("qty");
		try {
			String err = saleService.create(storeId, productId, qty, user.getId());
			if (err != null) {
				String[] parts = err.split("\\|", 2);
				req.setAttribute("errorField", parts[0]);
				req.setAttribute("message", parts.length > 1 ? parts[1] : err);
				req.setAttribute("pickedStoreId", storeId);
				req.setAttribute("pickedProductId", productId);
				req.setAttribute("pickedQty", rawQty);
				req.setAttribute("products", enabledProducts());
				req.setAttribute("stores", storeChoices(user));
				req.getRequestDispatcher("/secure/saleAdd.jsp").forward(req, resp);
				return;
			}
			resp.sendRedirect(req.getContextPath() + "/secure/saleList?ok=1");
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	private List<Product> enabledProducts() throws SQLException {
		List<Product> out = new ArrayList<>();
		for (Product p : productService.listAll()) {
			if (p.getStatus() == 1) {
				out.add(p);
			}
		}
		return out;
	}

	/** 店员/店长固定登录人门店；老板/区域经理从自己范围内的门店里选。 */
	private int resolveStore(User user, String picked) {
		if (user.getStoreId() != null) {
			return user.getStoreId();
		}
		int id = parseInt(picked);
		for (Store s : storeChoices(user)) {
			if (s.getId() == id) {
				return id;
			}
		}
		return 0;
	}

	private List<Store> storeChoices(User user) {
		Role role = Role.of(user.getRole());
		if (role == Role.BOSS || role == Role.REGION) {
			return StoreService.list(user, null);
		}
		List<Store> one = new ArrayList<>();
		if (user.getStoreId() != null) {
			Store s = StoreService.findById(user.getStoreId());
			if (s != null) {
				one.add(s);
			}
		}
		return one;
	}

	private User currentUser(HttpServletRequest req) {
		HttpSession session = req.getSession(false);
		return session == null ? null : (User) session.getAttribute("loginUser");
	}

	private static int parseInt(String s) {
		try {
			return Integer.parseInt(s.trim());
		} catch (Exception e) {
			return 0;
		}
	}
}
```

要点：
- `@WebServlet(urlPatterns = {"/secure/saleAdd", "/secure/saleList"})`。
- `/secure/saleList` 的 POST → 405。
- `saleAdd` 的 GET：`products` 只给上架的（`productService.listAll()` 过滤 `status==1`），`stores` 用 `storeChoices(user)`。
- 店员/店长 `storeId` 固定；老板/区域经理下拉选（`resolveStore` 同 StockServlet）。
- `saleList` GET：`staffFilter = scope == Scope.SELF ? user.getId() : null`。

### 4.2 `saleAdd.jsp`

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>出品录入 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page">
	<div class="card">
		<h1>出品录入</h1>
		<p class="sub">金额 = 数量 × 商品售价，由服务端计算（不信任页面）</p>

		<div class="msg error">${not empty message and empty errorField ? message : ''}</div>

		<form method="post" action="${ctx}/secure/saleAdd">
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
				<label for="productId">商品</label>
				<select id="productId" name="productId">
					<c:forEach var="p" items="${products}">
						<option value="${p.id}" ${pickedProductId==p.id?'selected':''}>${p.name}（¥${p.price}）</option>
					</c:forEach>
				</select>
				<span class="hint ${errorField=='productId'?'error':''}">${errorField=='productId'?message:''}</span>
			</div>
			<div class="row">
				<label for="qty">数量</label>
				<input id="qty" name="qty" value="${pickedQty}">
				<span class="hint ${errorField=='qty'?'error':''}">${errorField=='qty'?message:''}</span>
			</div>
			<div class="actions">
				<button class="btn" type="submit">提交出品</button>
				<a class="btn btn-secondary" href="${ctx}/secure/saleList">查看记录</a>
			</div>
		</form>
	</div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
```

### 4.3 `saleList.jsp`

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>销售流水 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
	<div class="card">
		<h1>${sessionScope.loginUser.role=='STAFF'?'我的记录':'销售流水'}</h1>
		<p class="sub">店员只看自己的记录；店长看本店；区域经理看本区；老板看全司</p>

		<div class="msg ok">${param.ok=='1'?'保存成功':''}</div>

		<table class="table-users">
			<thead>
				<tr><th>时间</th><th>门店</th><th>商品</th><th>数量</th><th>金额</th><th>操作人</th></tr>
			</thead>
			<tbody>
				<c:forEach var="x" items="${list}">
					<tr>
						<td>${x.createdAt}</td>
						<td>${x.storeName}</td>
						<td>${x.productName}</td>
						<td>${x.qty}</td>
						<td>${x.amount}</td>
						<td>${x.staffName}</td>
					</tr>
				</c:forEach>
				<c:if test="${empty list}">
					<tr><td colspan="6" class="empty">暂无记录</td></tr>
				</c:if>
			</tbody>
		</table>

		<div class="actions">
			<a class="btn" href="${ctx}/secure/saleAdd">出品录入</a>
		</div>
	</div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
```

学习点：`${x.productName}` / `${x.storeName}` / `${x.staffName}` 是 `Sale` 新加的展示字段；`<h1>` 用 `${sessionScope.loginUser.role=='STAFF'?'我的记录':'销售流水'}` 切换文案。

---

## 5. 第五步：原料 / 商品的只读收口

权限矩阵：原料档案老板/区域可写、**店长只读**；商品档案**只有老板可写**，区域经理/店长只读。`Perm` 里没有 MATERIAL_EDIT/PRODUCT_EDIT，所以在 Servlet 里判角色。

> ⚠️ 光加 `canWrite()` 方法**不算完**——必须在 `doGet` / `doPost` 里真的调用它，否则店长照样能写（D4 抄写时踩过这个坑）。

### 5.1 `MaterialServlet`（加 helper + 两个调用点）

```java
	/** 原料档案：老板、区域经理可写，店长只读（前期分析 2.2） */
	private static boolean canWrite(User user) {
		Role role = Role.of(user.getRole());
		return role == Role.BOSS || role == Role.REGION;
	}
```

`doGet` 里 `?edit=` 一行加上 `&& canWrite(user)`（店长点不到编辑表单，但 `/secure/material/list` 列表本身仍能看）：

```java
			if(id != null && !id.isBlank() && canWrite(user)) {
				editing = service.findById(Integer.parseInt(id));
			}
```

`doPost` 开头，在 `user == null` 判断**之后**加：

```java
		User user = currentUser(req);
		if(user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		if (!canWrite(user)) {
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
```

### 5.2 `ProductServlet`（加 helper + 一个分支挡 + doPost 挡）

```java
	/** 商品档案：只有老板可写；区域经理、店长只读（前期分析 2.2） */
	private static boolean canWrite(User user) {
		return Role.BOSS.equals(Role.of(user.getRole()));
	}
```

`doGet` 的 `/secure/product/edit` 分支**整个挡住**（区域经理/店长手输 URL 也进不去；`/secure/product/list` 的 GET 不挡，只读能看）：

```java
			if("/secure/product/edit".equals(path)) {
				if (!canWrite(user)) {
					resp.sendError(HttpServletResponse.SC_FORBIDDEN);
					return;
				}
				String id = req.getParameter("id");
				if(id != null && !id.isBlank()) {
					req.setAttribute("product", service.findById(Integer.parseInt(id)));
				}
				req.getRequestDispatcher("/secure/productEdit.jsp").forward(req, resp);
				return;
			}
```

`doPost` 开头，同样在 `user == null` 判断**之后**加：

```java
		if (!canWrite(user)) {
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
```

### 5.3 注意顺序

`canWrite(user)` 里要 `user.getRole()`，**必须放在 `user == null` 判断之后**，否则未登录请求会 NPE（500）而不是跳登录页。写反了虽然 `LoginFilter` 会先拦住 `/secure/*`，但顺序反着是不对的。

---

## 6. 第六步：跑起来验证

```bash
javac -encoding UTF-8 -d /tmp/mixue-check -cp "$TOMCAT/lib/servlet-api.jar:$TOMCAT/lib/jsp-api.jar" $(find src/main/java -name '*.java')
```

| # | 操作 | 期望 |
|---|---|---|
| 1 | `store1` → `/secure/stockAdjust` | 页面有本店 6 行库存 + 表单（门店下拉只有光谷店） |
| 2 | `store1` 调整糖浆：实际数量 2 → 提交 | 糖浆 qty=2.00；流水多一行 `ADJUST, change_qty=-8.00`（若原来是 10） |
| 3 | 实际数量填 -1 → 提交 | 红字「实际数量不能为负数」 |
| 4 | 实际数量 = 当前值 → 提交 | 允许，流水 `ADJUST 0.00`（差额 0） |
| 5 | `staff1` → `/secure/stockAdjust` | 403（STOCK_ADJUST 不在店员角色） |
| 6 | `staff1` → `/secure/saleAdd` | 200；门店下拉只有光谷店；商品 4 个（全上架） |
| 7 | `staff1` 出品：珍珠奶茶 × 3 → 提交 | 302 → `/secure/saleList?ok=1`；`sale` 多一行 `qty=3, amount=24.00, staff_id=5`（不是页面传的 amount） |
| 8 | 上一条再 POST 时手动加 `amount=9999` | 落库仍是 24.00（服务端重算） |
| 9 | `staff1` 数量 0 → 提交 | 红字「数量必须大于 0」 |
| 10 | `staff1` → `/secure/saleList` | 标题「我的记录」，只有 `staff_id=5` 的行 |
| 11 | `store1` → `/secure/saleList` | 标题「销售流水」，本店全部行 |
| 12 | `region` → `/secure/saleList` | 本区两店的行 |
| 13 | `boss` → `/secure/saleList` | 全司 |
| 14 | `boss` → `/secure/saleAdd` 选街道口店 出品 | 落 `store_id=2`，`staff_id=1`（老板自己） |
| 15 | `store1` → `/secure/material/list` POST 保存 | 403（店长只读） |
| 16 | `boss` → `/secure/material/list` 新增 | 302 成功（老板可写） |
| 17 | `region` → `/secure/product/edit` | 403（只有老板可写）；`region` 的 `/secure/product/list` 正常 200 |
| 18 | `boss` → `/secure/product/edit` 新增 | 302 成功 |

> 验证完还原：`DELETE FROM sale; DELETE FROM stock_log; UPDATE stock SET qty=4.00 WHERE store_id=1 AND material_id=4;`

---

## 7. 提交

```bash
git add docs/CONTRACT.md docs/B-D4开发指南.md \
        src/main/java/com/mixue/bean/Sale.java \
        src/main/java/com/mixue/dao/SaleDao.java src/main/java/com/mixue/dao/StockDao.java \
        src/main/java/com/mixue/service/StockService.java src/main/java/com/mixue/service/SaleService.java \
        src/main/java/com/mixue/servlet/StockServlet.java src/main/java/com/mixue/servlet/SaleServlet.java \
        src/main/java/com/mixue/servlet/MaterialServlet.java src/main/java/com/mixue/servlet/ProductServlet.java \
        src/main/webapp/secure/stockAdjust.jsp src/main/webapp/secure/saleAdd.jsp src/main/webapp/secure/saleList.jsp
git commit -m "feat(stock,sale): 库存调整与出品（事务/服务端计价），原料商品只读收口"
git push
```

---

## 8. 今天结束时应满足

- 库存调整是事务：`setQty` + `insertLog(ADJUST)` 同成功同回滚
- 出品落库 `amount` 由服务端算，页面传的任何金额都不起作用
- 店员的 `/secure/saleList` 只有自己的记录
- 店长不能写原料/商品；区域经理不能写商品
- 没有碰报表（D5：`ReportDao`/`ReportService`/`ReportServlet`/`reportDaily.jsp` + `ProductRank`）
