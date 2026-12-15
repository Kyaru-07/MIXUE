package com.mixue.service;

import java.security.SecureRandom;

import com.mixue.bean.User;
import com.mixue.dao.UserDao;
import com.mixue.util.HashUtil;

public class UserService {
	private static final String BOSS_USERNAME="boss";
	private static final String BOSS_INIT_PWD="Mixue@2026";
	
	private static final SecureRandom RND=new SecureRandom();
	private static final char[] HEX="0123456789abcdef".toCharArray();
	
	public static LoginResult login(String username,String password) {
		if(username==null||username.isEmpty()||password==null||password.isEmpty()) {
			return LoginResult.fail("username","请输入用户名和密码");
		}
		
		ensureBoss();
		
		User user=UserDao.findByUsername(username);
		if(user==null) {
			return LoginResult.fail("username","用户名不存在");
		}
		
		if(!HashUtil.sha256(user.getSalt()+password).equals(user.getPassword())){
			return LoginResult.fail("password","密码错误");
		}
		if(user.getStatus()==0) {
			return LoginResult.fail("username","该账户已停用");
		}
		return LoginResult.ok(user);
	}
	
	private static void ensureBoss() {
		if(UserDao.count()>0) {
			return;
		}
		String salt=newSalt();
		UserDao.insertBoss(BOSS_USERNAME, HashUtil.sha256(salt+BOSS_INIT_PWD), salt);
	}
	
	public static String changePassword(User user,String oldPassword,String newPassword) {
		if(!HashUtil.sha256(user.getSalt()+oldPassword).equals(user.getPassword())) {
			return "原密码不正确";
		}
		String salt=newSalt();
		String hash=HashUtil.sha256(salt+newPassword);
		if(UserDao.updatePassword(user.getId(), hash, salt)!=1) {
			return "修改密码失败，请重试";
		}
		user.setSalt(salt);
		user.setPassword(hash);
		user.setMustChangePwd(0);
		return null;
	}
	
	public static String newSalt() {
	    byte[] b = new byte[8];
	    RND.nextBytes(b);
	    StringBuilder sb = new StringBuilder(16);
	    for (byte x : b) {
	        sb.append(HEX[(x >> 4) & 0xF]).append(HEX[x & 0xF]);
	    }
	    return sb.toString();
	}
}
