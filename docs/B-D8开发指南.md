# B 方 D8 开发指南（12/22）：报告第四章 + 代码附录 + 打包提交

> 读者：B（李文欣）。**今天是交付日，不写功能代码**。B 的活：报告第四章「运行结果」逐图配文、附录「关键类」整理、`web3.zip` 打包。
> A 的活：报告第二、三章（技术规范/模块功能）。两边最后对一下目录和页码。
> 交付物：`报告.docx`（或学校模板）+ `web3.zip` + 仓库 `main` 的最终合并。

---

## 0. 上午先把仓库合拢

1. `git fetch origin && git rebase origin/main`，确认 `feat/stock` 能干净合到 `main`；
2. 看 `git log --oneline origin/main -10`：确认 A 的 store/employee/dashboard 提交都在，B 的 D2–D5 也都合进去了；
3. **`git status --short`**：只应出现 `.classpath`、`.settings/` 这类本机 Eclipse 文件（**永远不提交**）；`context.xml` 被 .gitignore 忽略（不含密码，不用提交）；`WEB-INF/lib/*.jar` 被 `*.jar` 忽略（提醒 A：JSTL 和 mysql 驱动他要自己配，或在 `.gitignore` 加 `!src/main/webapp/WEB-INF/lib/*.jar`）；
4. 在干净工作区跑一次 `javac`（全工程 0 错误）+ Tomcat 启动 + 四种角色各登录一次 + 越权 8 条抽查 2 条。**任何一步失败，先修再写报告。**

```bash
javac -encoding UTF-8 -d /tmp/final-check -cp "$TOMCAT/lib/servlet-api.jar:$TOMCAT/lib/jsp-api.jar" $(find src/main/java -name '*.java')
echo $?   # 必须是 0
```

---

## 1. 报告第四章「运行结果」的写法（B 负责）

模板要求一般是「系统运行截图 + 文字说明」。一章大约 10–14 页。按这个顺序写（和 D7 的 18 张图对上）：

| 小节 | 内容 | 用哪些图 |
|---|---|---|
| 4.1 登录与首页分流 | 四级角色登录后落到不同首页；说明「首页由 `Role.isDashboardHome()` 分流」 | 图 1–4 |
| 4.2 权限拦截与越权测试 | 403 页截图 + 表格列出 8 条测试的操作/期望/结果 | 图 5–6，D7 表 |
| 4.3 建号链 | 老板建店 → 区域建店长 → 店长建店员；说明 `sys_user.status` 禁用不删除 | 图 7–8 |
| 4.4 库存（入库事务） | 入库前后库存与流水对比；**回滚**怎么演示的；预警红字 | 图 9–11 |
| 4.5 出品与流水 | 服务端算金额（越权测试第 8 条）；店员我的记录 | 图 12 |
| 4.6 日报与驾驶舱 | 四种角色口径不同（同一个入口不同数据） | 图 13–16 |
| 4.7 数据库 | 7 张表 + 种子数据 + 表关系一句话 | 图 17–18 |

每张图的文字写法：**图在左/上，说明 2–4 句**，格式建议：

```
图 4-1 老板驾驶舱
说明：boss 登录后进入 dashboard.jsp，展示今日营业额、杯数、客单价、门店排行与库存预警。
数据来自 ReportService.todaySummary / storeRank / stockWarnings（B 实现），
日期口径为 CURDATE() 当日（见 ReportDao）。
```

要写到的关键事实（答辩会被问）：
- 权限三层：**菜单裁剪**（`MenuItem.forRole`）+ **请求拦截**（`AuthFilter` 前缀表）+ **数据范围**（`Scope` 拼 SQL）；
- 事务点：入库（`StockService.stockIn`）、库存调整（`StockService.adjust`）都是 `setAutoCommit(false)` → 两条 SQL → commit/rollback；
- 出品**不扣原料**、金额服务端算；
- `ReportService` 是全静态类，驾驶舱和日报共用；
- 四级角色的数据范围：ALL / REGION / STORE / SELF（SELF 在 `stock` 按本店、在 `sale` 按 `staff_id`）。

**不要**写自己没做到的（比如「导出 Excel」「配方管理」）；前期分析第 10 节砍掉的功能不要出现在报告里。

---

## 2. 代码附录（B 整理，A 审）

只贴**关键类**，不贴全部源码（模板通常要求附录 ≤ 10 页）。建议贴这 10 个：

| 顺序 | 类 | 为什么 |
|---|---|---|
| 1 | `StockDao`（节选 `listByScope`/`addQty`/`insertLog`） | 联表 + 事务 |
| 2 | `StockService.stockIn` | 事务范式（报告重点） |
| 3 | `SaleService.create` | 服务端计价（越权第 8 条） |
| 4 | `ReportDao`（节选 `summary`/`storeRank`/`stockWarnings`） | 聚合 + Scope + CURDATE |
| 5 | `ReportService` | 全静态 + 5 个方法 |
| 6 | `StockServlet`（节选 `resolveStore`） | 门店归属校验 |
| 7 | `SaleServlet`（节选 `saleList` GET） | SELF 用 `staff_id` |
| 8 | `AuthFilter`（A 的，节选 RULES + match） | 前缀最长匹配 |
| 9 | `Role.can` + `Perm` | 权限模型 |
| 10 | `sql/mixue.sql`（7 张表的建表语句，节选） | 表结构 |

格式：代码块前面一行 `文件名.java`，代码缩进保持；每段代码后加 1 句「说明」。代码里中文注释可以保留（报告里不碍事）。

---

## 3. 打包 `web3.zip`

按课程模板（一般是 Eclipse 导出或直接 zip 工程目录）：

```bash
cd /mnt/linuxdisk/01-Projects/coursework/JavaWeb
zip -r web3.zip MIXUE \
  -x 'MIXUE/.git/*' -x 'MIXUE/build/*' -x 'MIXUE/bin/*' \
  -x 'MIXUE/.settings/*' -x 'MIXUE/.classpath' -x 'MIXUE/.project' \
  -x 'MIXUE/src/main/webapp/META-INF/context.xml' \
  -x 'MIXUE/src/main/webapp/WEB-INF/lib/*'
```

要点：
- **不要**把 `.git`、`build/`/`bin/`、`context.xml`（含数据库密码）打进去；
- `WEB-INF/lib` 的 JSTL/mysql jar：如果学校要求 zip 能直接跑，就一起打；否则在 README 里写明要配——**按模板要求定**，拿不准问 A/老师；
- 解压后自查：目录里应有 `src/`、`sql/`、`docs/`、`src/main/webapp/secure/*.jsp`、`WEB-INF/web.xml`；`grep -r HOST .` 应该无（`context.xml` 已排除，`.example` 里是 `HOST` 占位符，可以留）。
- 名字按模板（`web3.zip` / `学号-姓名-实验三.zip` 等）。

---

## 4. 最终检查清单（提交前逐条打钩）

- [ ] `main` 分支含 A、B 全部提交；`git log --oneline -20` 无遗漏
- [ ] 四角色登录 OK：boss → dashboard；region → dashboard；store1/store2/staff → home
- [ ] 9 个 B 的页面全部 200：material/list、product/list、product/edit、stockList、stockIn、stockAdjust、saleAdd、saleList、reportDaily
- [ ] 越权 8 条（D7 表）实测通过，报告里有记录
- [ ] 入库、调整两个事务点演示过（有一次回滚）
- [ ] 18 张图齐全、编号与第四章引用对得上
- [ ] 报告里有：权限三层、事务点、出品不扣料、四级 Scope、`ReportService` 静态
- [ ] `web3.zip` 不含 `.git` / `context.xml` / `build`
- [ ] `docs/分工安排.md` 的「当前进度」不用改（已过时，A 的文档，不动）

---

## 5. 提交（今天的最后一步）

```bash
git add docs/B-D8开发指南.md
git commit -m "docs: D8 报告第四章与提交清单"
git push
```

报告 docx 和 `web3.zip` 按学校模板提交到指定平台（不在 Git 仓库里，仓库只放 md/代码）。

---

## 6. 交付后（如果还有时间）

- 把 8 条越权测试的「现场演示脚本」写成一页纸（谁登录 → 点哪 → 看到什么），答辩时照着点；
- 把答辩预判 8 问（前期分析第 12 节）过一遍，每个答案能指到具体类/方法；
- 备份 `mixue.sql` 原始种子数据（演示时如果造乱了，重跑 `sql/mixue.sql` 恢复）。
