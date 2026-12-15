package com.mixue.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class HashUtil {
	private HashUtil() {}
	
	public static String sha256(String text) {
		try {
			MessageDigest md=MessageDigest.getInstance("SHA-256");
			byte[] bytes=md.digest(text.getBytes(StandardCharsets.UTF_8));
			StringBuilder sb=new StringBuilder(64);
			for(byte b:bytes) {
				sb.append(Character.forDigit((b>>>4)&0xF,16));
				sb.append(Character.forDigit(b & 0xF, 16));
			}
			return sb.toString();
		}catch(NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256",e);
		}
	}
}
