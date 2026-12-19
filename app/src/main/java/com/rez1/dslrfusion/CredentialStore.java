package com.rez1.dslrfusion;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;

/** Stores only the private backend token, never an OpenAI API key. */
final class CredentialStore {
    private static final String ALIAS = "dslr_fusion_backend_token_v6";
    private final SharedPreferences prefs;
    CredentialStore(Context c){prefs=c.getSharedPreferences("fusion_server_v6",Context.MODE_PRIVATE);}
    String endpoint(){return prefs.getString("endpoint","");}
    private SecretKey key() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(!ks.containsAlias(ALIAS)){
            KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
            kg.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            kg.generateKey();
        }
        return (SecretKey)ks.getKey(ALIAS,null);
    }
    String token(){try{
        String e=prefs.getString("token",""),iv=prefs.getString("iv","");
        if(e.isEmpty()||iv.isEmpty())return "";
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
        return new String(c.doFinal(Base64.decode(e,Base64.NO_WRAP)),StandardCharsets.UTF_8);
    }catch(Exception e){return "";}}
    void save(String endpoint,String token,boolean remember) throws Exception{
        SharedPreferences.Editor ed=prefs.edit().putString("endpoint",endpoint);
        if(remember&&!token.isEmpty()){
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
            ed.putString("token",Base64.encodeToString(c.doFinal(token.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP));
            ed.putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP));
        }else ed.remove("token").remove("iv");
        ed.apply();
    }
    boolean oneTapAllowed(String endpoint,String token){return ConsentPolicy.allowed(prefs.getString("one_tap_consent",""),endpoint,token);}
    void grantOneTap(String endpoint,String token){String fingerprint=ConsentPolicy.fingerprint(endpoint,token);if(!fingerprint.isEmpty())prefs.edit().putString("one_tap_consent",fingerprint).apply();}
    void revokeOneTap(){prefs.edit().remove("one_tap_consent").apply();}
    void clear(){prefs.edit().clear().apply();}
}
