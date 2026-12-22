package com.mixue.service;

import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Supplier;
import com.mixue.dao.SupplierDao;

public class SupplierService {
	private final SupplierDao dao = new SupplierDao();

	public List<Supplier> list(String keyword) throws SQLException {
		String kw = keyword == null || keyword.trim().isEmpty() ? null : keyword.trim();
		return dao.list(kw);
	}

	/** 入库下拉用：只返回启用中的供应商 */
	public List<Supplier> listEnabled() throws SQLException {
		return dao.listEnabled();
	}

	public Supplier findById(int id) throws SQLException {
		return dao.findById(id);
	}

	/** 返回 null 表示成功，否则返回 "字段|错误信息" */
	public String save(Supplier s) throws SQLException {
		String err = validate(s);
		if (err != null) {
			return err;
		}
		if (s.getId() > 0) {
			return dao.update(s) == 1 ? null : "保存失败，请重试";
		}
		return dao.insert(s) == 1 ? null : "保存失败，请重试";
	}

	private String validate(Supplier s) throws SQLException {
		s.setName(trim(s.getName()));
		s.setContact(trim(s.getContact()));
		s.setPhone(trim(s.getPhone()));
		s.setRegion(trim(s.getRegion()));
		s.setAddress(trim(s.getAddress()));
		s.setRemark(trim(s.getRemark()));
		if (s.getStatus() != 0) {
			s.setStatus(1);
		}
		if (s.getName().isEmpty()) {
			return "name|供应商名称不能为空";
		}
		if (s.getName().length() > 50) {
			return "name|供应商名称不能超过 50 个字符";
		}
		if (s.getContact().length() > 30) {
			return "contact|联系人不能超过 30 个字符";
		}
		if (s.getPhone().length() > 20) {
			return "phone|电话不能超过 20 个字符";
		}
		if (!s.getPhone().isEmpty() && !s.getPhone().matches("[0-9-]{5,20}")) {
			return "phone|电话格式不正确";
		}
		if (s.getRegion().length() > 30) {
			return "region|区域不能超过 30 个字符";
		}
		if (s.getAddress().length() > 100) {
			return "address|地址不能超过 100 个字符";
		}
		if (s.getRemark().length() > 100) {
			return "remark|备注不能超过 100 个字符";
		}
		if (dao.existsName(s.getName(), s.getId() > 0 ? s.getId() : null)) {
			return "name|供应商名称已存在";
		}
		return null;
	}

	private static String trim(String s) {
		return s == null ? "" : s.trim();
	}
}
