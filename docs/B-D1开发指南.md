# B 方 D1 开发指南（12/15）：契约 + Bean + DAO 空壳

> 读者：B（李文欣）。分支 `feat/stock`。今天只做三样东西：`docs/CONTRACT.md`、`com.mixue.bean` 下的业务 Bean、`com.mixue.dao` 下的 DAO 空壳。
> 不做：任何实现 SQL、任何 Servlet、任何 JSP。D1 的目标是**把接口定死**，让别人（A）能基于你的签名并行开发。

---

## 先把 D1 的三个东西讲明白

一句话版：**Bean 是数据库表的 Java 翻译，DAO 是"以后要执行的 SQL 的方法名清单"，契约文档是这两样 + 路由规则的书面约定。**

### Bean（`com.mixue.bean.Material` 这类）是什么

- `sql/mixue.sql` 里每张表对应一个 Java 类，一行记录 = 一个对象。
- 表的一列 = 类的一个字段，列类型决定 Java 类型：`INT` → `int`、`VARCHAR` → `String`、`DECIMAL(10,2)` → `BigDecimal`、`DATETIME` → `LocalDateTime`、`NULL` 的列 → 包装类型（`Integer`）。
- 每个字段配 `getXxx` / `setXxx`，没有业务逻辑、没有构造器——它的职责只是"装数据"。
- `Material.java` 就是 `material` 表的翻译：`id/name/unit/unit_price/warn_qty/status` 六个字段一字不差搬过来。
- 所以这一项**不需要照抄**，对照 `CREATE TABLE` 逐列写就行；附录里的代码只是答案，写不出来再对。

### DAO 空壳是什么

- DAO 是"访问数据库"的类，里面每个方法对应以后要写的一条 SQL。D1 只写方法签名 + 一句 `UnsupportedOperationException`，不写 SQL。
- 为什么要先写空壳：你先把「原料怎么查、怎么加」的方法名和方法参数定好，A 的页面、Service 才能按这个签名写 JSP 和调用；明天 D2 你只要把方法体填上，签名不用改。
- 一个判断标准：**方法签名里出现 `Connection` 的，说明这个方法要参与事务**（入库、调整库存时，改库存和写流水必须用同一个连接，才能一起成功或一起回滚）。

### 契约文档是什么

- 把上面两样的**对外名字**写在一处：Session 里用户叫什么 key、每个 Servlet 路径需要哪个权限码、各 DAO 方法的签名、别人要用的 DTO 字段。
- A 看它写过滤器、写驾驶舱；你下一天看它写实现。文档定的东西冻结不改。

---

## 0. 先搞清边界（动手前看一遍）

| 能改 | 不能改 |
|---|---|
| `docs/CONTRACT.md`（新建） | `sql/mixue.sql`、`init.sql`（归 A，表结构要改找 A） |
| `src/main/java/com/mixue/bean/` 下你负责的 Bean | `User.java`、`Role.java`、`Perm.java`、`Scope.java`（已定稿，只读） |
| `src/main/java/com/mixue/dao/` 下你负责的 Dao 接口/类 | `DBUtil.java`（只读，直接用 `DBUtil.getConnection()`） |
| `src/main/java/com/mixue/service/` 下你负责的接口 | `LoginResult.java`、`LoginServlet`、`LoginFilter`、`MenuItem`（归 A） |
| | `web.xml`、`context.xml`、`style.css`、公共 JSP 片段（归 A） |

现有代码已经帮你把地基打好了，直接用：
- `com.mixue.bean.Role`：`can(Perm)` 判断权限，`Role.of(String)` 把字符串转枚举
- `com.mixue.bean.Perm`：11 个权限点枚举（`MATERIAL_VIEW`、`STOCK_IN`、`STOCK_VIEW`、`STOCK_ADJUST`、`PRODUCT_VIEW`、`SALE_CREATE`、`REPORT_VIEW` 等）
- `com.mixue.bean.Scope`：`Scope.of(Role)` 得到 `ALL / REGION / STORE / SELF`
- `com.mixue.dao.DBUtil`：`DBUtil.getConnection()`

**一个必须提前说清的事实**：`sql/mixue.sql` 里的种子账号明文密码是 `123456`（不是前期分析文档里写的 `Mixue@2026`），有 6 个账号：`boss`、`region`、`store1`、`store2`、`staff1`、`staff2`。契约文档里按实际 SQL 写。

---

## 1. 环境自检（5 分钟）

```bash
cd /mnt/linuxdisk/01-Projects/coursework/JavaWeb/MIXUE
git branch            # 必须显示 * feat/stock
git status            # 应为 clean
```

编译基线（不依赖 Eclipse 也能查语法）：

```bash
javac -encoding UTF-8 -d /tmp/mixue-check \
  -cp ~/.m2/repository/jakarta/servlet/jakarta.servlet-api/6.0.0/jakarta.servlet-api-6.0.0.jar \
  $(find src/main/java -name '*.java')
```

退出码为 0 说明当前代码能编译。**你每写完一类文件就跑一次这个命令**，别攒到最后。

要在本机跑起来（登录、看页面）还需要两件事，D1 可以等到最后再做：
1. 把 `src/main/webapp/META-INF/context.xml.example` 复制成同目录的 `context.xml`，填上远程 MySQL 的 host/用户名/密码（这个文件已被 `.gitignore` 忽略，不会进仓库）。
2. 用 Eclipse 把工程部署到 Tomcat 11 跑。A 还在补 `LoginServlet`/`LoginFilter`，现在点登录可能 404，不是你的问题。

---

## 2. 第一步：写 `docs/CONTRACT.md`（最重要，先写）

契约文档是给 A 和未来的你看的「接口说明书」。D1 定死之后，D2 起不许改签名；想加东西就加新方法。

### 2.1 文档骨架（照抄，然后填）

```markdown
# 业务模块契约（B 方维护，12/15 冻结）

## 1. Session 约定
- A 的 LoginServlet 登录成功后：`session.setAttribute("loginUser", user)`
- B 的所有 Servlet 取当前用户：`User user = (User) req.getSession().getAttribute("loginUser");`
- 数据范围：`Scope scope = Scope.of(Role.of(user.getRole()));`

## 2. 路由与权限码（A 的 AuthFilter 的 ROUTE_PERMS 照此配置）

| Servlet 路径 | 权限码 Perm | 说明 |
|---|---|---|
| /secure/material/list | MATERIAL_VIEW | 原料档案 |
| /secure/product/list | PRODUCT_VIEW | 商品档案 |
| /secure/stock/list | STOCK_VIEW | 库存查询 |
| /secure/stock/in | STOCK_IN | 入库 |
| /secure/stock/adjust | STOCK_ADJUST | 库存调整 |
| /secure/sale/add | SALE_CREATE | 出品录入 |
| /secure/sale/list | SALE_CREATE | 我的记录/销售流水 |
| /secure/report/daily | REPORT_VIEW | 日报 |

（只列你实际建的 Servlet，路径定死之后不准改。）

## 3. 数据范围写法（所有 DAO 的 WHERE 条件统一用）

| Scope | SQL 片段 | 参数 |
|---|---|---|
| ALL | 无 | — |
| REGION | `AND s.region = ?` | user.region |
| STORE | `AND s.id = ?` | user.storeId |
| SELF | `AND x.staff_id = ?` | user.id |

（`s` 是 store 表别名，`x` 是带操作人的表别名。不要用 if 在 Java 里过滤，一定拼进 SQL。）

## 4. 报表 DTO 与 ReportService（A 的驾驶舱依赖）

```java
public class Kpi { BigDecimal amount; int cups; BigDecimal avgPrice; }
public class StoreRank { int storeId; String storeName; String region; BigDecimal amount; int cups; }
public class StockWarn { int storeId; String storeName; int materialId; String materialName;
                         String unit; BigDecimal qty; BigDecimal warnQty; }

public interface ReportService {
    Kpi todaySummary(Scope scope, Integer storeId, String region);
    List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit);
    List<StockWarn> stockWarnings(Scope scope, Integer storeId);
}
```

## 5. Bean 清单（字段以 sql/mixue.sql 为准）
（列 Material / Product / Sale / StockLog / StockView 的字段名和类型）

## 6. 种子账号
（列 6 个账号、角色、密码 123456，以 sql/mixue.sql 为准）
```

### 2.2 怎么填才不返工

- 每条**签名**写成能直接复制进 Java 的形式，不要写「大概返回个列表」这种模糊话。
- 路由表里只写你 D2–D6 确实会建的 Servlet；拿不准的写在文档末尾「待定」区，定了再挪进主表。
- `Kpi.avgPrice` 的算法现在定下来：`amount / cups`，`cups == 0` 时返回 `BigDecimal.ZERO`。避免 A 在 JSP 里算。
- `Report` 三个方法的参数名和 `分工安排.md` 第 2 节一字不差，**别改**。

---

## 3. 第二步：写 Bean（`src/main/java/com/mixue/bean/`）

### 3.1 字段与类型对照（照着 `sql/mixue.sql` 抄）

| Bean | 字段 | Java 类型 | 说明 |
|---|---|---|---|
| `Material` | id | `int` | 主键 |
| | name | `String` | |
| | unit | `String` | `kg` / `L` / `个` |
| | unitPrice | `BigDecimal` | DECIMAL(10,2)，**不能用 double** |
| | warnQty | `BigDecimal` | 预警线 |
| | status | `int` | 1 启用 0 停用 |
| `Product` | id | `int` | |
| | name | `String` | |
| | price | `BigDecimal` | |
| | status | `int` | |
| `Sale` | id | `int` | |
| | storeId | `int` | |
| | productId | `int` | |
| | qty | `int` | 杯数，INT 列 |
| | amount | `BigDecimal` | 服务端算的 `qty × price` |
| | staffId | `int` | 操作人 `sys_user.id` |
| | createdAt | `LocalDateTime` | `DATETIME` 映射 |
| `StockLog` | id | `int` | |
| | storeId | `int` | |
| | materialId | `int` | |
| | changeQty | `BigDecimal` | 正数入库 / 负数出库 / 调整的差额 |
| | type | `String` | `IN` / `OUT` / `ADJUST`，用 String 存，不建枚举 |
| | refId | `Integer` | 可空（`INT NULL`） |
| | operatorId | `int` | |
| | remark | `String` | |
| | createdAt | `LocalDateTime` | |
| `StockView` | id | `int` | 查询用，不是表：库存行 + 关联信息 |
| | storeId / storeName | `int` / `String` | |
| | materialId / materialName | `int` / `String` | |
| | unit | `String` | |
| | qty / warnQty | `BigDecimal` | 列表里比较 `qty < warnQty` 标红字 |
| | unitPrice | `BigDecimal` | 选填，调拨/预警页面用 |

报表用的 3 个 DTO 还不急着写（D5 写报表时再加），但 `CONTRACT.md` 里先把字段定下来。

### 3.2 写法模板（以 `Material.java` 为例）

跟 `User.java` 一个风格：中文 Javadoc、字段私有、全 getter/setter。**缩进用 Tab**（Eclipse 默认，和现有文件一致）。

```java
package com.mixue.bean;

import java.math.BigDecimal;

/**
 * 对应 material 表（原料档案）。
 */
public class Material {
    private int id;
    private String name;
    private String unit;
    private BigDecimal unitPrice;
    private BigDecimal warnQty;
    private int status;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }
    // ……其余字段照抄这个模式：getXxx / setXxx

    /** 状态为 1 表示启用 */
    public boolean isEnabled() {
        return status == 1;
    }
}
```

要点：
- **不要写构造器**，用无参 new + setter（JSP EL 和反射都用得上）。
- `BigDecimal` 的 getter/setter 直接赋值，别在 Bean 里做计算。
- 三个 Bean（Material / Product / Sale / StockLog）只用 `java.math.BigDecimal` 和 `java.time.LocalDateTime` 两个 import，不引入任何第三方库。
- 写完 4 个 Bean 就跑一次第 1 节的编译命令。

---

## 4. 第三步：写 DAO 空壳（`src/main/java/com/mixue/dao/`）

### 4.1 空壳的规矩

- 方法签名写全，方法体只写一句话：`throw new UnsupportedOperationException("D3 实现");`
- **事务方法必须多带一个 `Connection conn` 参数**（入库、库存调整是两条 SQL 同一事务，连接由 Service 传进来）；普通查询方法不带 `Connection`，内部自己 `try (Connection conn = DBUtil.getConnection())`。
- 查询方法的参数统一带 `Scope scope` 和范围相关参数（`Integer storeId, String region`）——**仅限按门店/区域过滤的表**（`stock`、`sale`、报表）；全局档案表（`material`、`product`）没有 `store_id`，列表查询用无参，不要把用不上的参数挂上去。
- 返回值一律是 `List<Bean>`，不返回 `null`（实现时返空列表）。
- 可抛 `SQLException`。签名写 `throws SQLException`，空壳方法体里抛 `UnsupportedOperationException` 不影响编译。

### 4.2 方法清单（照这张表建类、建签名）

**`MaterialDao`**
```java
List<Material> list() throws SQLException;
Material findById(int id) throws SQLException;
void insert(Material m) throws SQLException;
void update(Material m) throws SQLException;
```
说明：原料是全局档案（没有 `store_id`），`list()` 无参；按门店区分的是 `stock` 表。`findById` 给入库/调整页面下拉框用。

**`ProductDao`**
```java
List<Product> listAll() throws SQLException;
Product findById(int id) throws SQLException;
void insert(Product p) throws SQLException;
void update(Product p) throws SQLException;
```

**`StockDao`**（注意带 `conn` 的是事务方法）
```java
List<StockView> listByScope(Scope scope, Integer storeId, String region) throws SQLException;
StockView findByStoreAndMaterial(Connection conn, int storeId, int materialId) throws SQLException;
void addQty(Connection conn, int storeId, int materialId, BigDecimal delta) throws SQLException;
void setQty(Connection conn, int storeId, int materialId, BigDecimal qty) throws SQLException;
void insertLog(Connection conn, StockLog log) throws SQLException;
List<StockLog> listLogs(Scope scope, Integer storeId, String region, int limit) throws SQLException;
```
说明：
- `addQty`：有记录就 `UPDATE stock SET qty = qty + ?`，没有记录就先 `INSERT`（入库用）。
- `setQty`：盘点调整，直接设成实际数量（调整用）。
- 两个都不写 `stock_log`，流水由 `insertLog` 单独插——**让调用方在同一个事务里决定要不要写流水**，这样「库存加了但没流水」的回滚测试才好演示。

**`SaleDao`**
```java
void insert(Connection conn, Sale sale) throws SQLException;
List<Sale> listByScope(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException;
```
说明：`Sale` 的 `insert` 也带 `conn`，D4 做事务时能复用；`staffId` 给店员「我的记录」用，其它角色传 `null`。

**`ReportDao`**（D5 实现，今天只立签名）
```java
Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException;
List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit) throws SQLException;
List<StockWarn> stockWarnings(Scope scope, Integer storeId) throws SQLException;
```
需要先在 `bean` 包建 `Kpi`、`StoreRank`、`StockWarn` 三个空壳 DTO（字段跟 `CONTRACT.md` 对齐），否则 `ReportDao` 编译不过。

### 4.3 写一个空壳给个样例（`MaterialDao.java`）

```java
package com.mixue.dao;

import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Material;

/**
 * material 表访问。D2 实现。
 */
public class MaterialDao {

    public List<Material> list() throws SQLException {
        throw new UnsupportedOperationException("D2 实现");
    }

    public Material findById(int id) throws SQLException {
        throw new UnsupportedOperationException("D2 实现");
    }

    public void insert(Material m) throws SQLException {
        throw new UnsupportedOperationException("D2 实现");
    }

    public void update(Material m) throws SQLException {
        throw new UnsupportedOperationException("D2 实现");
    }
}
```

其余 4 个 Dao 照这个套路写，每个方法体都是同一句 `throw new UnsupportedOperationException("Dn 实现");`。

### 4.4 常见坑

- import 写错最耗时：`java.sql.Connection`、`java.sql.SQLException`、`java.util.List`，Bean 用 `com.mixue.bean.*`。每次写完跑编译立刻报出来。
- 不要把 `Connection` 写成 `javax.sql` 的包（没有这个类，是 `java.sql.Connection`）。
- `addQty`/`setQty` 的参数类型是 `BigDecimal`，不要写 `double`。
- 别在 DAO 里引用 `HttpServletRequest`、`HttpSession`，DAO 只认 `Scope` 和普通参数。
- 一个类一个文件，位置 `src/main/java/com/mixue/dao/`。

---

## 5. 第四步：收尾与提交

### 5.1 验收清单（全打勾才能 commit）

- [ ] `docs/CONTRACT.md` 写完，包含 Session 约定、路由表、Scope 写法、ReportService 签名、Bean 清单、种子账号
- [ ] `bean/` 下有 `Material`、`Product`、`Sale`、`StockLog`、`StockView`、`Kpi`、`StoreRank`、`StockWarn`
- [ ] `dao/` 下有 `MaterialDao`、`ProductDao`、`StockDao`、`SaleDao`、`ReportDao`，方法签名与本文档 4.2 一致
- [ ] `javac` 编译命令退出码 0
- [ ] `git status` 里没有 `build/`、`context.xml`、`.class` 文件

### 5.2 提交命令

```bash
git add docs/CONTRACT.md src/main/java/com/mixue/bean src/main/java/com/mixue/dao
git commit -m "feat(contract): 冻结业务契约、Bean 与 DAO 空壳"
git push -u origin feat/stock
```

推送前先同步一下主分支（别人的代码可能已进）：

```bash
git fetch origin
git rebase origin/main
```

### 5.3 推完之后发给 A 的两句话

1. 登录成功后请把用户放进 session，key 用 `"loginUser"`：`session.setAttribute("loginUser", user)`。
2. `AuthFilter` 的 `ROUTE_PERMS` 请按 `docs/CONTRACT.md` 第 2 节的表配置。

---

## 6. 今天到此为止

D1 的所有产出就上面这些。**不要**顺手去写 DAO 实现或 JSP——D2 之前 A 的 `LoginServlet`/`AuthFilter` 没到位，写了也跑不起来。明天（D2 12/16）你的任务是「原料 + 商品（完整可跑）」，把 `MaterialDao`/`ProductDao` 的空壳填上 SQL，再写 `MaterialService`、`ProductService`、`MaterialServlet`、`ProductServlet` 和 `materialList.jsp`、`productList.jsp`、`productEdit.jsp`。

---

# 附录：D1 全部代码（按顺序复制即可）

> 路径说明：Bean 一律放 `src/main/java/com/mixue/bean/`，DAO 放 `src/main/java/com/mixue/dao/`。
> 每写完一组文件执行下面这条命令检查编译（退出码 0 才继续）：

```bash
javac -encoding UTF-8 -d /tmp/mixue-check \
  -cp ~/.m2/repository/jakarta/servlet/jakarta.servlet-api/6.0.0/jakarta.servlet-api-6.0.0.jar \
  $(find src/main/java -name "*.java")
```

## A1 契约文档：`docs/CONTRACT.md`

```markdown
# 业务模块契约（B 方维护，12/15 冻结）

## 1. Session 约定

- LoginServlet 登录成功后：`session.setAttribute("loginUser", user)`
- B 的 Servlet 取当前用户：`User user = (User) req.getSession().getAttribute("loginUser");`
- 数据范围：`Scope scope = Scope.of(Role.of(user.getRole()));`

## 2. 路由与权限码（A 的 AuthFilter 照此配置 ROUTE_PERMS）

| Servlet 路径 | 权限码 | 说明 |
|---|---|---|
| /secure/material/list | MATERIAL_VIEW | 原料档案 |
| /secure/product/list | PRODUCT_VIEW | 商品档案 |
| /secure/stock/list | STOCK_VIEW | 库存查询 |
| /secure/stock/in | STOCK_IN | 入库 |
| /secure/stock/adjust | STOCK_ADJUST | 库存调整 |
| /secure/sale/add | SALE_CREATE | 出品录入 |
| /secure/sale/list | SALE_CREATE | 我的记录 / 销售流水 |
| /secure/report/daily | REPORT_VIEW | 日报 |

## 3. 数据范围写法

| Scope | SQL 片段 | 参数 |
|---|---|---|
| ALL | 无 | — |
| REGION | `AND s.region = ?` | user.region |
| STORE | `AND s.id = ?` | user.storeId |
| SELF | `AND x.staff_id = ?` | user.id |

## 4. 报表 DTO 与 ReportService（A 的驾驶舱依赖）

（Java 代码见下面的 `ReportService` 契约块）

- avgPrice = amount / cups，cups == 0 时返回 BigDecimal.ZERO。

## 5. Bean 清单

| Bean | 字段 |
|---|---|
| Material | id, name, unit, unitPrice(BigDecimal), warnQty(BigDecimal), status |
| Product | id, name, price(BigDecimal), status |
| Sale | id, storeId, productId, qty, amount(BigDecimal), staffId, createdAt(LocalDateTime) |
| StockLog | id, storeId, materialId, changeQty(BigDecimal), type, refId(Integer), operatorId, remark, createdAt |
| StockView | id, storeId, storeName, materialId, materialName, unit, qty, warnQty, unitPrice |

## 6. 种子账号（以 sql/mixue.sql 为准）

boss / region / store1 / store2 / staff1 / staff2，明文密码均为 `123456`。
```

契约里的 `ReportService` 接口定义（放到 `src/main/java/com/mixue/service/ReportService.java` 时前面补 `package com.mixue.service;` 和 import）：

```java
public interface ReportService {
    Kpi todaySummary(Scope scope, Integer storeId, String region);
    List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit);
    List<StockWarn> stockWarnings(Scope scope, Integer storeId);
}
```

## A2 Bean：Material.java

```java
package com.mixue.bean;

import java.math.BigDecimal;

/**
 * 对应 material 表（原料档案）。
 */
public class Material {
	private int id;
	private String name;
	private String unit;
	private BigDecimal unitPrice;
	private BigDecimal warnQty;
	private int status;

	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getUnit() { return unit; }
	public void setUnit(String unit) { this.unit = unit; }
	public BigDecimal getUnitPrice() { return unitPrice; }
	public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
	public BigDecimal getWarnQty() { return warnQty; }
	public void setWarnQty(BigDecimal warnQty) { this.warnQty = warnQty; }
	public int getStatus() { return status; }
	public void setStatus(int status) { this.status = status; }

	/** 状态为 1 表示启用 */
	public boolean isEnabled() {
		return status == 1;
	}
}
```

## A3 Bean：Product.java

```java
package com.mixue.bean;

import java.math.BigDecimal;

/**
 * 对应 product 表（商品档案，只存名称与售价，不做配方）。
 */
public class Product {
	private int id;
	private String name;
	private BigDecimal price;
	private int status;

	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public BigDecimal getPrice() { return price; }
	public void setPrice(BigDecimal price) { this.price = price; }
	public int getStatus() { return status; }
	public void setStatus(int status) { this.status = status; }

	/** 状态为 1 表示上架 */
	public boolean isEnabled() {
		return status == 1;
	}
}
```

## A4 Bean：Sale.java

```java
package com.mixue.bean;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 对应 sale 表（销售流水）。出品只写这张表，不扣原料。
 */
public class Sale {
	private int id;
	private int storeId;
	private int productId;
	private int qty;
	private BigDecimal amount;
	private int staffId;
	private LocalDateTime createdAt;

	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
	public int getStoreId() { return storeId; }
	public void setStoreId(int storeId) { this.storeId = storeId; }
	public int getProductId() { return productId; }
	public void setProductId(int productId) { this.productId = productId; }
	public int getQty() { return qty; }
	public void setQty(int qty) { this.qty = qty; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public int getStaffId() { return staffId; }
	public void setStaffId(int staffId) { this.staffId = staffId; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
```

## A5 Bean：StockLog.java

```java
package com.mixue.bean;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 对应 stock_log 表（库存流水）。type 取值 IN / OUT / ADJUST。
 */
public class StockLog {
	private int id;
	private int storeId;
	private int materialId;
	private BigDecimal changeQty;
	private String type;
	private Integer refId;
	private int operatorId;
	private String remark;
	private LocalDateTime createdAt;

	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
	public int getStoreId() { return storeId; }
	public void setStoreId(int storeId) { this.storeId = storeId; }
	public int getMaterialId() { return materialId; }
	public void setMaterialId(int materialId) { this.materialId = materialId; }
	public BigDecimal getChangeQty() { return changeQty; }
	public void setChangeQty(BigDecimal changeQty) { this.changeQty = changeQty; }
	public String getType() { return type; }
	public void setType(String type) { this.type = type; }
	public Integer getRefId() { return refId; }
	public void setRefId(Integer refId) { this.refId = refId; }
	public int getOperatorId() { return operatorId; }
	public void setOperatorId(int operatorId) { this.operatorId = operatorId; }
	public String getRemark() { return remark; }
	public void setRemark(String remark) { this.remark = remark; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
```

## A6 查询行：StockView.java

```java
package com.mixue.bean;

import java.math.BigDecimal;

/**
 * 库存列表行（stock 联 material、store 的查询结果），不是表。
 */
public class StockView {
	private int id;
	private int storeId;
	private String storeName;
	private int materialId;
	private String materialName;
	private String unit;
	private BigDecimal qty;
	private BigDecimal warnQty;
	private BigDecimal unitPrice;

	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
	public int getStoreId() { return storeId; }
	public void setStoreId(int storeId) { this.storeId = storeId; }
	public String getStoreName() { return storeName; }
	public void setStoreName(String storeName) { this.storeName = storeName; }
	public int getMaterialId() { return materialId; }
	public void setMaterialId(int materialId) { this.materialId = materialId; }
	public String getMaterialName() { return materialName; }
	public void setMaterialName(String materialName) { this.materialName = materialName; }
	public String getUnit() { return unit; }
	public void setUnit(String unit) { this.unit = unit; }
	public BigDecimal getQty() { return qty; }
	public void setQty(BigDecimal qty) { this.qty = qty; }
	public BigDecimal getWarnQty() { return warnQty; }
	public void setWarnQty(BigDecimal warnQty) { this.warnQty = warnQty; }
	public BigDecimal getUnitPrice() { return unitPrice; }
	public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

	/** 库存低于预警线，页面用来标红 */
	public boolean isWarning() {
		return qty != null && warnQty != null && qty.compareTo(warnQty) < 0;
	}
}
```

## A7 报表 DTO（Kpi / StoreRank / StockWarn）

### Kpi.java

```java
package com.mixue.bean;

import java.math.BigDecimal;

/** 驾驶舱今日汇总：营业额 / 杯数 / 客单价。 */
public class Kpi {
	private BigDecimal amount;
	private int cups;
	private BigDecimal avgPrice;
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public int getCups() { return cups; }
	public void setCups(int cups) { this.cups = cups; }
	public BigDecimal getAvgPrice() { return avgPrice; }
	public void setAvgPrice(BigDecimal avgPrice) { this.avgPrice = avgPrice; }
}
```

### StoreRank.java

```java
package com.mixue.bean;

import java.math.BigDecimal;

/** 驾驶舱门店排行的一行。 */
public class StoreRank {
	private int storeId;
	private String storeName;
	private String region;
	private BigDecimal amount;
	private int cups;
	public int getStoreId() { return storeId; }
	public void setStoreId(int storeId) { this.storeId = storeId; }
	public String getStoreName() { return storeName; }
	public void setStoreName(String storeName) { this.storeName = storeName; }
	public String getRegion() { return region; }
	public void setRegion(String region) { this.region = region; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public int getCups() { return cups; }
	public void setCups(int cups) { this.cups = cups; }
}
```

### StockWarn.java

```java
package com.mixue.bean;

import java.math.BigDecimal;

/** 驾驶舱库存预警的一行。 */
public class StockWarn {
	private int storeId;
	private String storeName;
	private int materialId;
	private String materialName;
	private String unit;
	private BigDecimal qty;
	private BigDecimal warnQty;
	public int getStoreId() { return storeId; }
	public void setStoreId(int storeId) { this.storeId = storeId; }
	public String getStoreName() { return storeName; }
	public void setStoreName(String storeName) { this.storeName = storeName; }
	public int getMaterialId() { return materialId; }
	public void setMaterialId(int materialId) { this.materialId = materialId; }
	public String getMaterialName() { return materialName; }
	public void setMaterialName(String materialName) { this.materialName = materialName; }
	public String getUnit() { return unit; }
	public void setUnit(String unit) { this.unit = unit; }
	public BigDecimal getQty() { return qty; }
	public void setQty(BigDecimal qty) { this.qty = qty; }
	public BigDecimal getWarnQty() { return warnQty; }
	public void setWarnQty(BigDecimal warnQty) { this.warnQty = warnQty; }
}
```

## A8 DAO 空壳：MaterialDao.java

```java
package com.mixue.dao;

import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Material;

/** material 表访问。D2 实现。 */
public class MaterialDao {

	public List<Material> list() throws SQLException {
		throw new UnsupportedOperationException("D2 实现");
	}

	public Material findById(int id) throws SQLException {
		throw new UnsupportedOperationException("D2 实现");
	}

	public void insert(Material m) throws SQLException {
		throw new UnsupportedOperationException("D2 实现");
	}

	public void update(Material m) throws SQLException {
		throw new UnsupportedOperationException("D2 实现");
	}
}
```

## A9 DAO 空壳：ProductDao.java

```java
package com.mixue.dao;

import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Product;

/** product 表访问。D2 实现。 */
public class ProductDao {

	public List<Product> listAll() throws SQLException {
		throw new UnsupportedOperationException("D2 实现");
	}

	public Product findById(int id) throws SQLException {
		throw new UnsupportedOperationException("D2 实现");
	}

	public void insert(Product p) throws SQLException {
		throw new UnsupportedOperationException("D2 实现");
	}

	public void update(Product p) throws SQLException {
		throw new UnsupportedOperationException("D2 实现");
	}
}
```

## A10 DAO 空壳：StockDao.java

```java
package com.mixue.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Scope;
import com.mixue.bean.StockLog;
import com.mixue.bean.StockView;

/** stock 与 stock_log 表访问。带 Connection 的方法参与 Service 的事务。D3 实现。 */
public class StockDao {

	public List<StockView> listByScope(Scope scope, Integer storeId, String region) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public StockView findByStoreAndMaterial(Connection conn, int storeId, int materialId) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public void addQty(Connection conn, int storeId, int materialId, BigDecimal delta) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public void setQty(Connection conn, int storeId, int materialId, BigDecimal qty) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public void insertLog(Connection conn, StockLog log) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public List<StockLog> listLogs(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}
}
```

## A11 DAO 空壳：SaleDao.java

```java
package com.mixue.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Sale;
import com.mixue.bean.Scope;

/** sale 表访问。D4 实现。 */
public class SaleDao {

	public void insert(Connection conn, Sale sale) throws SQLException {
		throw new UnsupportedOperationException("D4 实现");
	}

	public List<Sale> listByScope(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
		throw new UnsupportedOperationException("D4 实现");
	}
}
```

## A12 DAO 空壳：ReportDao.java

```java
package com.mixue.dao;

import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Kpi;
import com.mixue.bean.Scope;
import com.mixue.bean.StockWarn;
import com.mixue.bean.StoreRank;

/** 报表查询。D5 实现。 */
public class ReportDao {

	public Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException {
		throw new UnsupportedOperationException("D5 实现");
	}

	public List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		throw new UnsupportedOperationException("D5 实现");
	}

	public List<StockWarn> stockWarnings(Scope scope, Integer storeId) throws SQLException {
		throw new UnsupportedOperationException("D5 实现");
	}
}
```

## A13 提交

```bash
git status --short          # 只应出现 docs/CONTRACT.md、docs/B-D1开发指南.md 和 java 文件
git add docs/CONTRACT.md docs/B-D1开发指南.md src/main/java/com/mixue/bean src/main/java/com/mixue/dao
git commit -m "feat(contract): 冻结业务契约、Bean 与 DAO 空壳"
git push -u origin feat/stock
```
