package kz.qaita.application.service;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.*;
import java.util.Base64;
public final class PasswordHasher {
    private static final SecureRandom RANDOM=new SecureRandom();
    private PasswordHasher(){}
    public static String salt(){byte[] salt=new byte[16];RANDOM.nextBytes(salt);return Base64.getEncoder().encodeToString(salt);}
    public static String hash(char[] password,String salt){
        PBEKeySpec spec=new PBEKeySpec(password,Base64.getDecoder().decode(salt),120_000,256);
        try{return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());}
        catch(GeneralSecurityException e){throw new IllegalStateException("PBKDF2",e);}
        finally{spec.clearPassword();}
    }
    public static boolean verify(char[] password,String salt,String saved){
        return MessageDigest.isEqual(Base64.getDecoder().decode(hash(password,salt)),Base64.getDecoder().decode(saved));
    }
}
