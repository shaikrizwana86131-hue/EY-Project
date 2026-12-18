package com.skillsync.util;
import java.nio.charset.StandardCharsets;
import java.security.*;

public final class OtpUtil {
    private static final SecureRandom RANDOM=new SecureRandom();
    private OtpUtil(){}
    public static String generateSixDigitOtp(){return String.format("%06d",RANDOM.nextInt(1_000_000));}
    public static String hashOtp(String otp){
        try{
            byte[] hash=MessageDigest.getInstance("SHA-256").digest(otp.getBytes(StandardCharsets.UTF_8));
            StringBuilder value=new StringBuilder();
            for(byte item:hash) value.append(String.format("%02x",item));
            return value.toString();
        }catch(NoSuchAlgorithmException exception){throw new IllegalStateException("Secure OTP hashing unavailable",exception);}
    }
    public static boolean matches(String otp,String storedHash){
        if(otp==null||storedHash==null)return false;
        return MessageDigest.isEqual(hashOtp(otp).getBytes(StandardCharsets.UTF_8),storedHash.getBytes(StandardCharsets.UTF_8));
    }
}
