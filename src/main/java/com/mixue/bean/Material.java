package com.mixue.bean;

import java.math.BigDecimal;

public class Material {
	private int id;
	private String name;
	private String unit;
	private BigDecimal unit_price;
	private BigDecimal warn_qty;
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
	public BigDecimal getUnit_price() {
		return unit_price;
	}
	public void setUnit_price(BigDecimal unit_price) {
		this.unit_price = unit_price;
	}
	public BigDecimal getWarn_qty() {
		return warn_qty;
	}
	public void setWarn_qty(BigDecimal warn_qty) {
		this.warn_qty = warn_qty;
	}
	public int getStatus() {
		return status;
	}
	public void setStatus(int status) {
		this.status = status;
	}
	
	public boolean isEnable() {
		return status == 1;
	}
}
