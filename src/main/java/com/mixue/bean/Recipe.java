package com.mixue.bean;

import java.math.BigDecimal;

/**
 * 商品配方：做 1 份商品需要消耗多少某原料。
 */
public class Recipe {
	private int id;
	private int productId;
	private int materialId;
	private BigDecimal qtyPerUnit;
	private String materialName;
	private String unit;

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getProductId() {
		return productId;
	}

	public void setProductId(int productId) {
		this.productId = productId;
	}

	public int getMaterialId() {
		return materialId;
	}

	public void setMaterialId(int materialId) {
		this.materialId = materialId;
	}

	public BigDecimal getQtyPerUnit() {
		return qtyPerUnit;
	}

	public void setQtyPerUnit(BigDecimal qtyPerUnit) {
		this.qtyPerUnit = qtyPerUnit;
	}

	public String getMaterialName() {
		return materialName;
	}

	public void setMaterialName(String materialName) {
		this.materialName = materialName;
	}

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}
}
