package com.mixue.service;

import com.mixue.bean.User;

public class LoginResult {
	private final boolean success;
	private final User user;
	private final String message;
	private final String field;
	
	private LoginResult(boolean success,User user,String message,String field) {
		this.success=success;
		this.user=user;
		this.message=message;
		this.field=field;
	}
	
	public static LoginResult ok(User user) {
		return new LoginResult(true,user,null,null);
	}
	
	public static LoginResult fail(String message) {
		return new LoginResult(false,null,message,null);
	}
	
	public static LoginResult fail(String field,String message) {
		return new LoginResult(false,null,message,field);
	}
	
	public boolean isSuccess() {
		return success;
	}
	
	public User getUser() {
		return user;
	}
	
	public String getMessage() {
		return message;
	}
	
	public String getField() {
		return field;
	}
}