package in.sharenest.util;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.Base64;
public final class PasswordUtil {
 private static final int ITERATIONS=65536, KEY_LENGTH=256;
 private PasswordUtil() {}
 public static String hash(String password){
  try{byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);byte[] key=derive(password.toCharArray(),salt);
   return ITERATIONS+":"+Base64.getEncoder().encodeToString(salt)+":"+Base64.getEncoder().encodeToString(key);
  }catch(Exception e){throw new IllegalStateException("Password hashing failed.",e);}
 }
 public static boolean verify(String password,String stored){
  try{String[] p=stored.split(":");byte[] salt=Base64.getDecoder().decode(p[1]),expected=Base64.getDecoder().decode(p[2]);
   byte[] actual=derive(password.toCharArray(),salt);if(actual.length!=expected.length)return false;
   int diff=0;for(int i=0;i<actual.length;i++)diff|=actual[i]^expected[i];return diff==0;
  }catch(Exception e){return false;}
 }
 private static byte[] derive(char[] password,byte[] salt)throws Exception{
  PBEKeySpec spec=new PBEKeySpec(password,salt,ITERATIONS,KEY_LENGTH);
  try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
  finally{spec.clearPassword();}
 }
}
