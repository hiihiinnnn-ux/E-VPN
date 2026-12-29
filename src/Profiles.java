package space.eos.evpn;
import android.content.Context;
import android.security.keystore.*;
import java.io.*;
import java.nio.file.*;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import com.wireguard.config.Config;

final class Profiles {
 static final String NAME="space.eos.evpn.profile";
 static Path path(Context c){return new File(c.getNoBackupFilesDir(),"profile.bin").toPath();}
 static SecretKey key(boolean create) throws Exception {
  KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);
  if(s.containsAlias(NAME))return (SecretKey)s.getKey(NAME,null);
  if(!create)throw new IOException();
  KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder(NAME,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
  return g.generateKey();
 }
 static void save(Context c,InputStream in) throws Exception {
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  byte[] chunk=new byte[4096];int n;
  while((n=in.read(chunk))!=-1){if(buf.size()+n>65536)throw new IOException();buf.write(chunk,0,n);}
  byte[] bytes=buf.toByteArray();
  try {
   Config cfg=Config.parse(new ByteArrayInputStream(bytes));
   if(cfg.getInterface().getAddresses().isEmpty() || cfg.getPeers().isEmpty()
    || cfg.getPeers().stream().noneMatch(p->p.getEndpoint().isPresent()&&!p.getAllowedIps().isEmpty()))throw new IOException();
   Cipher enc=Cipher.getInstance("AES/GCM/NoPadding");enc.init(Cipher.ENCRYPT_MODE,key(true));
   if(enc.getIV().length!=12)throw new IOException();
   ByteArrayOutputStream sealed=new ByteArrayOutputStream();sealed.write(enc.getIV());sealed.write(enc.doFinal(bytes));
   Path dest=path(c),tmp=dest.resolveSibling("import.tmp");
   Files.write(tmp,sealed.toByteArray());Files.move(tmp,dest,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{Arrays.fill(bytes,(byte)0);Arrays.fill(chunk,(byte)0);}
 }
 static Config load(Context c)throws Exception{
  byte[] data=Files.readAllBytes(path(c));Cipher dec=Cipher.getInstance("AES/GCM/NoPadding");
  dec.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,data,0,12));
  byte[] plain=dec.doFinal(data,12,data.length-12);
  try{return Config.parse(new ByteArrayInputStream(plain));}finally{Arrays.fill(plain,(byte)0);}
 }
 static void forget(Context c)throws Exception{
  Files.deleteIfExists(path(c));KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);s.deleteEntry(NAME);
 }
}
