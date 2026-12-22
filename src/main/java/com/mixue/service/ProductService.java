package com.mixue.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mixue.bean.Product;
import com.mixue.bean.Recipe;
import com.mixue.dao.DBUtil;
import com.mixue.dao.ProductDao;
import com.mixue.dao.RecipeDao;

public class ProductService {
	private final ProductDao dao = new ProductDao();
	private final RecipeDao recipeDao = new RecipeDao();

    public List<Product> listAll() throws SQLException {
        return dao.listAll();
    }

    public Product findById(int id) throws SQLException {
        return dao.findById(id);
    }

    public List<Recipe> recipesOf(int productId) throws SQLException {
        return recipeDao.listByProduct(productId);
    }

    /** 只保存商品本身（不带配方） */
    public String save(Product p) throws SQLException {
        String err = validateProduct(p);
        if (err != null) {
            return err;
        }
        if (p.getId() > 0) {
            dao.update(p);
        } else {
            dao.insert(p);
        }
        return null;
    }

    /**
     * 保存商品并整体替换配方（同一事务）。
     * 新增/编辑商品必须至少配置一条配方。
     */
    public String save(Product p, List<Recipe> recipes) throws SQLException {
        String err = validateProduct(p);
        if (err != null) {
            return err;
        }
        if (recipes == null || recipes.isEmpty()) {
            return "recipes|必须至少配置一条配方（原料 + 每份用量）";
        }
        Set<Integer> seen = new HashSet<>();
        for (Recipe r : recipes) {
            if (r.getMaterialId() <= 0) {
                return "recipes|请选择配方中的原料";
            }
            if (r.getQtyPerUnit() == null || r.getQtyPerUnit().compareTo(BigDecimal.ZERO) <= 0) {
                return "recipes|配方用量必须大于 0";
            }
            if (!seen.add(r.getMaterialId())) {
                return "recipes|同一原料不能重复添加";
            }
        }
        Connection conn = DBUtil.getConnection();
        try {
            conn.setAutoCommit(false);
            int pid;
            if (p.getId() > 0) {
                dao.update(conn, p);
                pid = p.getId();
            } else {
                pid = dao.insert(conn, p);
            }
            recipeDao.replaceForProduct(conn, pid, recipes);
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

    private String validateProduct(Product p) {
        if (p.getName() == null || p.getName().isBlank()) {
            return "name|商品名称不能为空";
        }
        BigDecimal price = p.getPrice();
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            return "price|售价不能为负数";
        }
        return null;
    }
}
