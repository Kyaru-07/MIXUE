package com.mixue.bean;

import java.math.BigDecimal;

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
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getUnit() {
		return unit;
	}
	public void setUnit(String unit) {
		this.unit = unit;
	}
	public BigDecimal getUnitPrice() {
		return unitPrice;
	}
	public void setUnitPrice(BigDecimal unitPrice) {
		this.unitPrice = unitPrice;
	}
	public BigDecimal getWarnQty() {
		return warnQty;
	}
	public void setWarnQty(BigDecimal warnQty) {
		this.warnQty = warnQty;
	}
	public int getStatus() {
		return status;
	}
	public void setStatus(int status) {
		this.status = status;
	}
	
	public boolean isEnabled() {
		return status == 1;
	}
}
