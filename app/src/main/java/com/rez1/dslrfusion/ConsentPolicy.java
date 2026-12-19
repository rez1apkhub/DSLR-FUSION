package com.rez1.dslrfusion;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Consent is scoped to a particular HTTPS backend and backend account. */
public final class ConsentPolicy {
    private ConsentPolicy(){}
    public static String fingerprint(String endpoint,String token){
        if(endpoint==null||token==null||endpoint.isEmpty()||token.isEmpty())return "";
        try{
            MessageDigest md=MessageDigest.getInstance("SHA-256");
            byte[] bytes=md.digest(("fusion-v6.1-paid-cloud-consent\n"+endpoint+"\n"+token).getBytes(StandardCharsets.UTF_8));
            StringBuilder result=new StringBuilder();
            for(byte x:bytes)result.append(Character.forDigit((x>>>4)&15,16)).append(Character.forDigit(x&15,16));
            return result.toString();
        }catch(Exception unavailable){return "";}
    }
    public static boolean allowed(String saved,String endpoint,String token){
        String current=fingerprint(endpoint,token);
        return !current.isEmpty()&&current.equals(saved);
    }
}
