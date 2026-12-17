package com.mixue.service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Product;
import com.mixue.dao.ProductDao;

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
