# B 方 D3 开发指南（12/17）：库存查询 + 入库 + 库存流水

> 读者：B（李文欣）。分支 `feat/stock`（先 `git fetch origin && git rebase origin/main`，你现在应已在 `aa21268` 之上）。
> 今天交付：`StockDao` 填实现、`StockLog` 加两个展示字段、新增 `StockService` / `StockServlet` / `stockList.jsp` / `stockIn.jsp`。
> 今天**不做**：库存调整（`/secure/stockAdjust`，D4）、`Sale*`（D4）、`Report*`（D5）。
> 本指南是**唯一依据**；`docs/CONTRACT.md` 是双方契约（含修订记录），指南与契约冲突时以契约为准并立刻告知 A。

---

## ⚠️ 先看：D3 的 3 个「有争议/易踩」的决定（都已写进 CONTRACT 修订记录）

| # | 决定 | 为什么 | 你要做什么 |
|---|---|---|---|
| 1 | **`StockLog` 加 `materialName` / `storeName` 两个仅展示字段**（非表列，`listLogs` 联表带出，`insertLog` 不写） | 流水表要显示原料名/店名，`stock_log` 表只有 id | **第一步就做（1.0 节），再做 `StockDao`**。不加 → `mapLog` 里 `l.setStoreName(...)` 编译不过 |
| 2 | 路由用 **`/secure/stockList`、`/secure/stockIn`**，**不许**用 `/secure/stock/list` | A 的 `AuthFilter` 是「最长前缀」：`/secure/stock/list` 只会匹配 `/secure/stock`→STOCK_VIEW，店员就能打开入库页（越权） | 照指南写；`CONTRACT.md` 已改，别改回去 |
| 3 | `addQty` 用「先 `UPDATE`，影响 0 行再 `INSERT`」（**当前指南这样写**） | 教学上最直白；但并发首次入库时两个线程可能同时 INSERT → 撞 `UNIQUE(store_id, material_id)` | 现在**照指南写就行**；也可换成一条 `INSERT ... ON DUPLICATE KEY UPDATE qty = qty + VALUES(qty)`（更稳，我在 MySQL 8.4 试过）。要换就说一声，我改指南 |

> 除这三条，D3 不动 D1 的任何 DAO 签名、不加 `insertStock` / `storeOptions` 之类新方法；门店下拉用 A 的 `StoreService.list(user, null)`。

---

## 0. 开工前（必须做）

```bash
git fetch origin
git rebase origin/main          # 把 A 的 store/employee 两次提交并进来（已确认无冲突）
```

现在 `MenuItem` 里与库存相关的三条路径（A 已改）是：

| 菜单 | 路径 | 权限点 |
|---|---|---|
| 库存查看 | `/secure/stockList` | STOCK_VIEW |
| 原料入库 | `/secure/stockIn` | STOCK_IN |
| 库存调整 | `/secure/stockAdjust` | STOCK_ADJUST |

A 的 `AuthFilter.RULES` 是**最长前缀**表（`/secure/stockIn`、`/secure/stockAdjust`、`/secure/stock`），所以 B 的 Servlet **必须**用上面这三个路径，**不能用** `/secure/stock/list` 这种斜杠写法（只会匹配 `/secure/stock` → STOCK_VIEW，店员就能打开入库页）。`CONTRACT.md` 已按此改过，别再改回去。

---

## 先把 D3 要学的讲明白

### 1. 事务：库存数和流水必须一起成功

入库要写两张表：`stock.qty` 加数、`stock_log` 插一行。只成功一半就坏了（对账对不上）。写法：

```java
Connection conn = DBUtil.getConnection();
try {
    conn.setAutoCommit(false);   // 关掉自动提交 = 开事务
    ... 改 stock（dao.addQty）...
    ... 插 stock_log（dao.insertLog）...
    conn.commit();               // 两条都成功才提交
} catch (SQLException e) {
    conn.rollback();             // 任一条失败全回滚
    throw e;
} finally {
    conn.setAutoCommit(true);    // 从连接池借来的连接还回去之前恢复
    conn.close();
}
```

关键点：**这条连接要一路传给两条 SQL**。所以 D1 里签名带 `Connection` 的方法（`findByStoreAndMaterial`、`addQty`、`setQty`、`insertLog`）**不能自己 `DBUtil.getConnection()`**；只有 `listByScope`、`listLogs` 这种单条查询才自己开连接。这就是 D1 把 `Connection` 写进签名的原因。

### 2. Scope → SQL 条件（D3 第一次真用上）

| Scope | 条件 | 绑什么 |
|---|---|---|
| ALL（老板） | 无 | — |
| REGION（区域经理） | `AND s.region = ?` | `user.getRegion()` |
| STORE（店长） | `AND s.id = ?` | `user.getStoreId()` |
| SELF（店员） | `AND s.id = ?` | `user.getStoreId()` |

> ⚠ SELF 特例：`stock` / `stock_log` 没有 `staff_id` 列，店员按前期分析 2.2「库存查询 ○ 本店只读」处理 → 用 storeId 过滤本店。**不要**照抄契约表的 `x.staff_id`（那是 `sale` 的写法）。这一条 `CONTRACT.md` 第 3 节「备注」已写明。

条件字符串集中在 `scopeSql(Scope)`，参数绑定集中在 `bindScope(ps, i, ...)`，`listByScope` 和 `listLogs` 共用。

### 3. 预警红字

`StockView.isWarning()`（D1 已写）：`qty < warnQty` 返回 true；JSP 用 `${v.warning}`（EL 把 `isWarning()` 认作属性 `warning`）。

### 4. 按角色给门店下拉（写操作）

写库存要指定门店：
- 店长 / 店员：`user.getStoreId()` 非空 → **固定本店**，页面传的 `storeId` 一律忽略（防篡改）。
- 老板 / 区域经理：`user.getStoreId()` 为 null → 从下拉选，选项用 **A 现成的 `StoreService.list(user, null)`**（老板=全部门店，区域经理=本区门店）。选中值必须在这份列表里，否则拒绝。

**不要**自己写 `storeOptions` 查 `store` 表（A 的 `StoreService` 已经覆盖）。

---

## 1. 第一步：`StockDao` 填实现（6 个方法，签名不动）

> ⚠️ **动手顺序：先做下面的 1.0（给 `StockLog` 加两个字段），再写 `StockDao`。** 不是可选项——`mapLog` 里的 `l.setStoreName(...)` / `l.setMaterialName(...)` 要用它们，不加就编译不过。

### 1.0 先做：`StockLog` 加两个「仅展示」字段（契约修订已登记）

`stock_log` 表只有 `material_id` / `store_id`，但流水表要显示店名、原料名。在 `StockLog` 里加两个**非表字段**，`insertLog` 不写它们：

```java
	// ---- 以下两个字段不是 stock_log 的列，仅用于查询展示（listLogs 联表带出，insertLog 不写）----
	private String materialName;
	private String storeName;

	public String getMaterialName() { return materialName; }
	public void setMaterialName(String materialName) { this.materialName = materialName; }
	public String getStoreName() { return storeName; }
	public void setStoreName(String storeName) { this.storeName = storeName; }
```

（`docs/CONTRACT.md` 第 5 节 Bean 清单 + 第 7 节修订记录 12/17 已登记：`StockLog + materialName, storeName`。`mapLog` 里 `l.setStoreName(rs.getString("store_name")); l.setMaterialName(rs.getString("material_name"));`）

路径 `src/main/java/com/mixue/dao/StockDao.java`。**D1 的 6 个签名一个都不改、不新增方法。**

| 方法 | 用途 | 是否自开连接 |
|---|---|---|
| `listByScope(Scope, Integer storeId, String region)` | 库存列表（stock ⋈ store ⋈ material） | 是 |
| `findByStoreAndMaterial(Connection, int, int)` | 调整时读当前库存 | 否（用传入连接） |
| `addQty(Connection, int, int, BigDecimal)` | 入库：有则 `qty = qty + ?`，无则 INSERT | 否 |
| `setQty(Connection, int, int, BigDecimal)` | 调整：直接设实际数量 | 否 |
| `insertLog(Connection, StockLog)` | 写流水 | 否 |
| `listLogs(Scope, Integer, String, int limit)` | 最近流水 | 是 |

> `addQty` 的「无则 INSERT」写在方法内部（`UPDATE` 影响 0 行就 `INSERT INTO stock`），**不要**加 `insertStock` 之类的新方法——D1 契约里没有。

```java
package com.mixue.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Scope;
import com.mixue.bean.StockLog;
import com.mixue.bean.StockView;

/**
 * stock / stock_log 表访问。
 * 带 Connection 参数的方法参与 Service 的事务（连接由 Service 传入并负责关闭）。
 */
public class StockDao {

	public List<StockView> listByScope(Scope scope, Integer storeId, String region) throws SQLException {
		String sql = "SELECT k.id, k.store_id, k.material_id, k.qty,"
				+ " s.name AS store_name, m.name AS material_name,"
				+ " m.unit, m.warn_qty, m.unit_price"
				+ " FROM stock k"
				+ " JOIN store s ON s.id = k.store_id"
				+ " JOIN material m ON m.id = k.material_id"
				+ " WHERE 1 = 1" + scopeSql(scope)
				+ " ORDER BY k.store_id, k.material_id";
		List<StockView> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bindScope(ps, 1, scope, storeId, region);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					rows.add(mapView(rs));
				}
			}
		}
		return rows;
	}

	public StockView findByStoreAndMaterial(Connection conn, int storeId, int materialId) throws SQLException {
		String sql = "SELECT k.id, k.store_id, k.material_id, k.qty,"
				+ " s.name AS store_name, m.name AS material_name,"
				+ " m.unit, m.warn_qty, m.unit_price"
				+ " FROM stock k"
				+ " JOIN store s ON s.id = k.store_id"
				+ " JOIN material m ON m.id = k.material_id"
				+ " WHERE k.store_id = ? AND k.material_id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, storeId);
			ps.setInt(2, materialId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? mapView(rs) : null;
			}
		}
	}

	/** 入库用：有记录就 UPDATE qty = qty + ?，没有记录就 INSERT。 */
	public void addQty(Connection conn, int storeId, int materialId, BigDecimal delta) throws SQLException {
		String sql = "UPDATE stock SET qty = qty + ? WHERE store_id = ? AND material_id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setBigDecimal(1, delta);
			ps.setInt(2, storeId);
			ps.setInt(3, materialId);
			if (ps.executeUpdate() > 0) {
				return;
			}
		}
		String insert = "INSERT INTO stock (store_id, material_id, qty) VALUES (?, ?, ?)";
		try (PreparedStatement ps = conn.prepareStatement(insert)) {
			ps.setInt(1, storeId);
			ps.setInt(2, materialId);
			ps.setBigDecimal(3, delta);
			ps.executeUpdate();
		}
	}

	/** 调整用：直接设成实际数量。 */
	public void setQty(Connection conn, int storeId, int materialId, BigDecimal qty) throws SQLException {
		String sql = "UPDATE stock SET qty = ? WHERE store_id = ? AND material_id = ?";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setBigDecimal(1, qty);
			ps.setInt(2, storeId);
			ps.setInt(3, materialId);
			ps.executeUpdate();
		}
	}

	public void insertLog(Connection conn, StockLog log) throws SQLException {
		String sql = "INSERT INTO stock_log (store_id, material_id, change_qty, type, ref_id, operator_id, remark)"
				+ " VALUES (?, ?, ?, ?, ?, ?, ?)";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, log.getStoreId());
			ps.setInt(2, log.getMaterialId());
			ps.setBigDecimal(3, log.getChangeQty());
			ps.setString(4, log.getType());
			if (log.getRefId() == null) {
				ps.setNull(5, Types.INTEGER);
			} else {
				ps.setInt(5, log.getRefId());
			}
			ps.setInt(6, log.getOperatorId());
			ps.setString(7, log.getRemark());
			ps.executeUpdate();
		}
	}

	public List<StockLog> listLogs(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		String sql = "SELECT l.id, l.store_id, l.material_id, l.change_qty, l.type, l.ref_id,"
				+ " l.operator_id, l.remark, l.created_at,"
				+ " s.name AS store_name, m.name AS material_name"
				+ " FROM stock_log l"
				+ " JOIN store s ON s.id = l.store_id"
				+ " JOIN material m ON m.id = l.material_id"
				+ " WHERE 1 = 1" + scopeSql(scope)
				+ " ORDER BY l.created_at DESC, l.id DESC"
				+ " LIMIT ?";
		List<StockLog> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			int i = bindScope(ps, 1, scope, storeId, region);
			ps.setInt(i, limit);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					rows.add(mapLog(rs));
				}
			}
		}
		return rows;
	}

	private String scopeSql(Scope scope) {
		if (scope == Scope.REGION) {
			return " AND s.region = ?";
		}
		if (scope == Scope.STORE || scope == Scope.SELF) {
			// stock / stock_log 没有 staff_id：店长按本店；店员按本店只读（前期分析 2.2：库存查询 ○本店只读）
			return " AND s.id = ?";
		}
		return "";
	}

	private int bindScope(PreparedStatement ps, int i, Scope scope, Integer storeId, String region)
			throws SQLException {
		if (scope == Scope.REGION) {
			ps.setString(i++, region);
		} else if (scope == Scope.STORE || scope == Scope.SELF) {
			ps.setInt(i++, storeId);
		}
		return i;
	}

	private StockView mapView(ResultSet rs) throws SQLException {
		StockView v = new StockView();
		v.setId(rs.getInt("id"));
		v.setStoreId(rs.getInt("store_id"));
		v.setStoreName(rs.getString("store_name"));
		v.setMaterialId(rs.getInt("material_id"));
		v.setMaterialName(rs.getString("material_name"));
		v.setUnit(rs.getString("unit"));
		v.setQty(rs.getBigDecimal("qty"));
		v.setWarnQty(rs.getBigDecimal("warn_qty"));
		v.setUnitPrice(rs.getBigDecimal("unit_price"));
		return v;
	}

	private StockLog mapLog(ResultSet rs) throws SQLException {
		StockLog l = new StockLog();
		l.setId(rs.getInt("id"));
		l.setStoreId(rs.getInt("store_id"));
		l.setMaterialId(rs.getInt("material_id"));
		l.setChangeQty(rs.getBigDecimal("change_qty"));
		l.setType(rs.getString("type"));
		int ref = rs.getInt("ref_id");
		l.setRefId(rs.wasNull() ? null : ref);
		l.setOperatorId(rs.getInt("operator_id"));
		l.setRemark(rs.getString("remark"));
		l.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
		l.setStoreName(rs.getString("store_name"));
		l.setMaterialName(rs.getString("material_name"));
		return l;
	}
}
```

要点：
- 联查必须写列名，别 `SELECT *`（`id`/`store_id` 重名）。
- `WHERE 1 = 1` 后拼条件，ALL 时也是合法 SQL。
- `ref_id` 可空：`ps.setNull(5, Types.INTEGER)`；读时 `rs.getInt("ref_id")` 后紧跟 `rs.wasNull()` 才知道是 NULL。
- `LIMIT ?` 也要占位符；`ORDER BY created_at DESC, id DESC` 同秒稳定。
- `listLogs` 联了 `store` 和 `material`，多带 `store_name` / `material_name`（见下一步的 `StockLog` 展示字段）。

---

## 2. 第二步：`StockService`（校验 + 事务编排）

路径 `src/main/java/com/mixue/service/StockService.java`。

```java
package com.mixue.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Scope;
import com.mixue.bean.StockLog;
import com.mixue.bean.StockView;
import com.mixue.dao.DBUtil;
import com.mixue.dao.MaterialDao;
import com.mixue.dao.StockDao;

/**
 * 库存业务：查询（带 Scope）+ 入库（事务）+ 库存调整（事务，D4 用）。
 * 两个写操作都是课程要求的「事务点」：改库存和写流水必须同时成功或同时回滚。
 */
public class StockService {

	private final StockDao dao = new StockDao();
	private final MaterialDao materialDao = new MaterialDao();

	public List<StockView> list(Scope scope, Integer storeId, String region) throws SQLException {
		return dao.listByScope(scope, storeId, region);
	}

	public List<StockLog> logs(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		return dao.listLogs(scope, storeId, region, limit);
	}

	/**
	 * 入库：qty 必须 > 0。
	 * 校验失败返回 "字段|提示"，成功返回 null。
	 * 事务：setAutoCommit(false) → addQty（有则加、无则插）→ insertLog(IN) → commit；异常 rollback。
	 */
	public String stockIn(int storeId, int materialId, BigDecimal qty, int operatorId, String remark)
			throws SQLException {
		if (storeId <= 0) {
			return "storeId|没有可用的门店";
		}
		if (materialId <= 0 || materialDao.findById(materialId) == null) {
			return "materialId|请选择原料";
		}
		if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
			return "qty|入库数量必须大于 0";
		}
		Connection conn = DBUtil.getConnection();
		try {
			conn.setAutoCommit(false);
			dao.addQty(conn, storeId, materialId, qty);

			StockLog log = new StockLog();
			log.setStoreId(storeId);
			log.setMaterialId(materialId);
			log.setChangeQty(qty);
			log.setType("IN");
			log.setRefId(null);
			log.setOperatorId(operatorId);
			log.setRemark(remark == null || remark.isBlank() ? "入库" : remark.trim());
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

要点：
- 校验在 `setAutoCommit(false)` **之前**；不合法直接 `return "字段|提示"`。
- `materialDao.findById(materialId) == null` → 「请选择原料」。`stock` 表**没有外键**，数据库不会拦你，必须自己查。
- 用 try/catch/finally 而不是 try-with-resources：catch 里要先 `rollback()`，try-with-resources 会先把连接关了。finally 里 `setAutoCommit(true)` 再 `close()`。
- 返回 `String` 的风格与 D2 的 `MaterialService.save` 一致（成功 null，失败 `"字段|提示"`）。
- **D3 只写 `stockIn`**；`adjust`（库存调整）D4 再加。

---

## 3. 第三步：`StockServlet`（`/secure/stockList` + `/secure/stockIn`）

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
 * 库存两个路由（库存调整 /secure/stockAdjust 在 D4 加）：
 *   /secure/stockList STOCK_VIEW  库存查询 + 最近流水
 *   /secure/stockIn   STOCK_IN    入库（事务）
 * 查询按登录人的 Scope 过滤；写操作的 storeId：店长固定本店，老板/区域经理从下拉选（在范围内）。
 */
@WebServlet(urlPatterns = {"/secure/stockList", "/secure/stockIn"})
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
		int storeId = resolveStore(user, req.getParameter("storeId"));
		int materialId = parseInt(req.getParameter("materialId"));
		String rawQty = req.getParameter("qty");
		BigDecimal qty = parseDecimal(rawQty);
		String remark = trim(req.getParameter("remark"));

		try {
			String err;
			if (storeId <= 0) {
				err = "storeId|请选择门店";
			} else {
				err = service.stockIn(storeId, materialId, qty, user.getId(), remark);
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
				forward(req, resp, "/secure/stockIn.jsp");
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

要点：
- `@WebServlet(urlPatterns = {...})` 一次映射两路由，`req.getServletPath()` 区分。
- `storeChoices(user)`：老板/区域经理 → `StoreService.list(user, null)`；店长/店员 → 用 `StoreService.findById(user.getStoreId())` 包成一个元素的 List（下拉里只有自己的店，仍能显示）。
- `resolveStore(user, picked)`：`user.getStoreId() != null` 直接返回登录人的店（忽略表单值）；否则从 `storeChoices` 里找 `picked`，找不到返回 0 → 报「请选择门店」。
- `/secure/stockList` 的 POST 返回 405（列表页没有表单）。
- 错误回显用 `pickedStoreId/pickedMaterialId/pickedQty/remark` 回填，和 D2 的 `editing` 一样是 PRG 模式。
- `currentUser` 取 `"loginUser"`（A 的 `LoginFilter.LOGIN_USER`，可 `import com.mixue.filter.LoginFilter;` 用常量）。

---

## 4. 第四步：两个 JSP

路径 `src/main/webapp/secure/`。**这次开始用 A 的公共片段**（`common/header.jspf`、`common/nav.jspf`、`common/footer.jspf`，D2 时还没有，现在有了），并套 `<div class="page">` / `<div class="card">`。

### 4.1 `stockList.jsp`

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>库存查询 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
	<div class="card">
		<h1>库存查询</h1>
		<p class="sub">低于预警线的原料用红字标出；数据按登录人的范围过滤</p>

		<div class="msg ok">${param.ok=='1'?'保存成功':''}</div>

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
	</div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
```

### 4.2 `stockIn.jsp`

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>原料入库 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page">
	<div class="card">
		<h1>原料入库</h1>
		<p class="sub">库存 +1 和写流水在同一个事务里；门店取自登录账号（店长）或下拉选择（老板/区域经理）</p>

		<div class="msg error">${not empty message and empty errorField ? message : ''}</div>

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
				<a class="btn btn-secondary" href="${ctx}/secure/stockList">取消</a>
			</div>
		</form>
	</div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
```

学习点：
- 片段用 `<%@ include file="/common/header.jspf" %>`（静态包含，路径从 webapp 根开始）。
- `${v.warning}` → `isWarning()`；`${g.storeName}` → 刚加的展示字段。
- `<select>` 的 `selected` 回填用 `${pickedStoreId==s.id?'selected':''}`（`pickedStoreId` 是 Servlet 放进 request 的整数）。
- 失败时 `errorField` 定位到对应 `.hint`。

---

## 5. 第五步：跑起来验证

先编译：

```bash
javac -encoding UTF-8 -d /tmp/mixue-check -cp "$TOMCAT/lib/servlet-api.jar:$TOMCAT/lib/jsp-api.jar" $(find src/main/java -name '*.java')
```

（Eclipse 里：`git fetch/rebase` 后 F5 刷新、Project → Clean、重启 Tomcat；`META-INF/context.xml` 指向本机库；`WEB-INF/lib` 放 JSTL + mysql 驱动。）

| # | 操作 | 期望 |
|---|---|---|
| 1 | `store1/123456` → `/secure/stockList` | 只看到「武汉光谷店」6 行；糖浆 4.00 < 预警 6.00 → 红字「低于预警」 |
| 2 | `staff1/123456` → `/secure/stockList` | 200，本店 6 行（只读，无入库按钮可点） |
| 3 | `region/123456` → `/secure/stockList` | 12 行（两店都在华中一区） |
| 4 | `boss/123456` → `/secure/stockList` | 12 行 |
| 5 | `store1` → `/secure/stockIn` | 门店下拉只有「武汉光谷店」，原料 6 个 |
| 6 | `store1` 入库糖浆 6 → 提交 | 302 回 `/secure/stockList?ok=1`；糖浆 4→10 预警消失；最近流水多一行 `IN 6.00` |
| 7 | `store1` 提交时改 `storeId=2`（改表单） | 仍然只加**本店**（店铺参数被忽略） |
| 8 | `boss` → `/secure/stockIn` | 门店下拉有「武汉光谷店」「武汉街道口店」；选街道口店入库 → 只加 2 号店 |
| 9 | 数量填 0 / -1 / 留空 → 提交 | 数量框右边红字「入库数量必须大于 0」，不回跳、不落库 |
| 10 | 改 `materialId=999` 直接 POST | 红字「请选择原料」，`stock`/`stock_log` 都不多行 |
| 11 | `staff1` 手输 `/secure/stockIn` | 403（无 STOCK_IN） |
| 12 | 复查库 | `SELECT store_id,material_id,qty FROM stock WHERE store_id=1 AND material_id=4;` / `SELECT id,change_qty,type,operator_id,remark FROM stock_log ORDER BY id DESC LIMIT 5;` |

> 测试完把造的数据还原：`UPDATE stock SET qty=4.00 WHERE store_id=1 AND material_id=4; DELETE FROM stock_log;`

---

## 6. 提交

```bash
git add docs/CONTRACT.md docs/B-D3开发指南.md \
        src/main/java/com/mixue/bean/StockLog.java \
        src/main/java/com/mixue/dao/StockDao.java \
        src/main/java/com/mixue/service/StockService.java \
        src/main/java/com/mixue/servlet/StockServlet.java \
        src/main/webapp/secure/stockList.jsp src/main/webapp/secure/stockIn.jsp
git commit -m "feat(stock): 库存查询与入库（事务），按 Scope 过滤"
git push
```

不要 `git add -A`（`.classpath`、`.settings/` 是本机 Eclipse 设置，永远不提交）。

---

## 7. 今天结束时应满足

- `StockDao` 6 个方法全是实现，无 `UnsupportedOperationException`
- 库存页按 Scope 过滤、预警红字、最近流水有店名/原料名
- 入库是事务：库存和流水同成功同回滚
- 路由用的是 `/secure/stockList`、`/secure/stockIn`
- `setQty` 已实现但**还没人调用**（D4 的 `stockAdjust` 用它）
- D4 预告：库存调整（`/secure/stockAdjust`）+ 出品（`Sale*`）
