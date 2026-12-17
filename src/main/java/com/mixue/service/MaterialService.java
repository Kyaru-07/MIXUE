package com.mixue.service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Material;
import com.mixue.dao.MaterialDao;

public class MaterialService {
	private final MaterialDao dao = new MaterialDao();
	
	public List<Material> list() throws SQLException{
		return dao.list();
	}
	
	public Material findById(int id) throws SQLException{
		return dao.findById(id);
	}
	
	public String save(Material m) throws SQLException{
		String err = validate(m);
		if(err != null) {
			return err;
		}
		if(m.getId() > 0) {
			dao.update(m);
		}else {
			dao.insert(m);
		}
		return null;
	}
	
	private String validate(Material m) {
		if(m.getName() == null || m.getName().isBlank()) {
			return "name|原料名称不能为空";
		}
		if(m.getUnit() == null || m.getUnit().isBlank()) {
			return "unit|单位不能为空";
		}
		BigDecimal price = m.getUnitPrice();
		if(price == null || price.compareTo(BigDecimal.ZERO) < 0) {
			return "unitPrice|单价不能为负数";
		}
		BigDecimal warn = m.getWarnQty();
		if(warn == null || warn.compareTo(BigDecimal.ZERO) < 0) {
			return "warnQty|预警线不能为负数";
		}
		return null;
	}
}
