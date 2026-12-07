package com.angel.optimizer;

import android.content.Context;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.math.BigInteger;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.*;
import javax.crypto.Cipher;
import android.util.Base64;

/** Local, owner-authorized legacy ADB session. No unauthenticated fallback. */
final class TvConnection implements Closeable {
 private Socket socket; private InputStream in; private OutputStream out; private int next=1, max=4096;
 private static final int CNXN=0x4e584e43, AUTH=0x48545541, OPEN=0x4e45504f, OKAY=0x59414b4f, CLSE=0x45534c43, WRTE=0x45545257;
 private final KeyPair keys;
 private final Context context;
 private final tv.cleanyour.app.AngelDeviceTool shared;
 TvConnection(Context context,tv.cleanyour.app.AngelDeviceTool shared) {
  this.context=context.getApplicationContext(); this.shared=shared; this.keys=null;
 }
 private AuthorizedTransport modern;
 TvConnection(Context c) throws Exception {
  shared=null;context=c.getApplicationContext();File file=new File(c.getFilesDir(),"authorized-key.bin");
  if(file.exists()) { try(DataInputStream d=new DataInputStream(new FileInputStream(file))){ byte[] a=new byte[d.readInt()]; d.readFully(a); byte[] b=new byte[d.readInt()];d.readFully(b); KeyFactory k=KeyFactory.getInstance("RSA");keys=new KeyPair(k.generatePublic(new X509EncodedKeySpec(a)),k.generatePrivate(new PKCS8EncodedKeySpec(b))); } }
  else { KeyPairGenerator g=KeyPairGenerator.getInstance("RSA");g.initialize(2048);keys=g.generateKeyPair();try(DataOutputStream d=new DataOutputStream(new FileOutputStream(file))){byte[] a=keys.getPublic().getEncoded(),b=keys.getPrivate().getEncoded(); d.writeInt(a.length);d.write(a);d.writeInt(b.length);d.write(b);} }
 }
 private static byte[] utf(String s){return s.getBytes(java.nio.charset.StandardCharsets.UTF_8);}
 private void send(int cmd,int a,int b,byte[] data)throws IOException{int sum=0;for(byte x:data)sum+=x&255; ByteBuffer h=ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);h.putInt(cmd).putInt(a).putInt(b).putInt(data.length).putInt(sum).putInt(~cmd);out.write(h.array());out.write(data);out.flush();}
 private static class Packet {int cmd,a,b;byte[] data;}
 private Packet read()throws IOException{DataInputStream d=new DataInputStream(in);byte[] h=new byte[24];d.readFully(h);ByteBuffer b=ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);Packet p=new Packet();p.cmd=b.getInt();p.a=b.getInt();p.b=b.getInt();int len=b.getInt(),checksum=b.getInt(),magic=b.getInt();if(magic!=~p.cmd||len<0||len>1048576)throw new IOException("Resposta inválida");p.data=new byte[len];d.readFully(p.data);int sum=0;for(byte x:p.data)sum+=x&255;if(checksum!=0&&sum!=checksum)throw new IOException("Checksum inválido");return p;}
 private byte[] signature(byte[] token)throws Exception{if(token.length!=20)throw new IOException("Token inválido");byte[] prefix={0x30,0x21,0x30,0x09,0x06,0x05,0x2b,0x0e,0x03,0x02,0x1a,0x05,0x00,0x04,0x14};ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(prefix);b.write(token);Cipher c=Cipher.getInstance("RSA/ECB/PKCS1Padding");c.init(Cipher.ENCRYPT_MODE,keys.getPrivate());return c.doFinal(b.toByteArray());}
 private byte[] pub(){RSAPublicKey k=(RSAPublicKey)keys.getPublic();BigInteger n=k.getModulus(),base=BigInteger.ONE.shiftLeft(32),rr=BigInteger.ONE.shiftLeft(4096).mod(n);ByteBuffer b=ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN);b.putInt(64).putInt(n.modInverse(base).negate().intValue());for(int i=0;i<64;i++)b.putInt(n.shiftRight(i*32).intValue());for(int i=0;i<64;i++)b.putInt(rr.shiftRight(i*32).intValue());b.putInt(k.getPublicExponent().intValue());return utf(Base64.encodeToString(b.array(),Base64.NO_WRAP)+" angel@optimizer\0");}
 void connect(String host,int port)throws Exception{close();InetAddress address=InetAddress.getByName(host);if(!address.isSiteLocalAddress()&&!address.isLinkLocalAddress())throw new IOException("Use somente o IP local da sua TV");socket=new Socket();socket.connect(new InetSocketAddress(address,port),5000);socket.setSoTimeout(60000);in=socket.getInputStream();out=socket.getOutputStream();send(CNXN,0x01000000,4096,utf("host::\0"));int tries=0;while(true){Packet p=read();if(p.cmd==CNXN){if(tries==0){close();throw new IOException("Depuração sem autenticação recusada");}max=Math.max(1024,Math.min(p.b,65536));socket.setSoTimeout(15000);return;}if(p.cmd!=AUTH||p.a!=1||tries>1)throw new IOException("ADB não autorizado ou requer pareamento moderno");send(AUTH,tries++==0?2:3,0,tries==1?signature(p.data):pub());}}
 private int open(String service,int local)throws Exception{send(OPEN,local,0,utf(service+"\0"));Packet p=read();if(p.cmd!=OKAY||p.b!=local)throw new IOException("Serviço recusado");return p.a;}
 void pairModern(String host,int port,String code)throws Exception{if(modern==null)modern=new AuthorizedTransport(context);if(!modern.pairLocal(host,port,code))throw new IOException("Pareamento recusado");}
 void connectModern(String host,int port)throws Exception{if(modern==null)modern=new AuthorizedTransport(context);modern.connectLocal(host,port);}
 private String shell(String fixed)throws Exception{if(shared!=null)return shared.execute(fixed);if(modern!=null){if(!modern.isConnected())throw new IOException("SESSION_LOST");return modern.readService(fixed);}if(!isActive())throw new IOException("SESSION_LOST");int local=next++,remote=open("shell:"+fixed,local);ByteArrayOutputStream buf=new ByteArrayOutputStream();while(true){Packet p=read();if(p.b!=local)throw new IOException("Canal inválido");if(p.cmd==WRTE){if(buf.size()+p.data.length>1048576)throw new IOException("Resposta grande");buf.write(p.data);send(OKAY,local,remote,new byte[0]);}else if(p.cmd==CLSE){send(CLSE,local,remote,new byte[0]);return buf.toString("UTF-8").trim();}}}
 String model()throws Exception{return shell("getprop ro.product.model");}
 boolean isActive(){if(shared!=null)return shared.isConnected();return modern!=null?modern.isConnected():socket!=null&&!socket.isClosed()&&in!=null&&out!=null;}
 String identity()throws Exception{String id=shell("settings get secure android_id");if(!id.matches("[0-9a-fA-F]{8,32}"))throw new IOException("Identidade do dispositivo não disponível");byte[] hash=MessageDigest.getInstance("SHA-256").digest(utf(id+":"+model()));StringBuilder result=new StringBuilder();for(byte b:hash)result.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return result.toString();}
 String memory()throws Exception{return shell("cat /proc/meminfo");}
 String memoryByProcess()throws Exception{return shell("dumpsys meminfo");}
 String storage()throws Exception{return shell("df -k /data");}
 String cpu()throws Exception{return shell("cat /proc/stat");}
 String apps()throws Exception{return shell("pm list packages -3");}
 String network()throws Exception{return shell("dumpsys wifi | head -60");}
 String thermal()throws Exception{return shell("dumpsys thermalservice | head -60");}
 String uptime()throws Exception{return shell("cat /proc/uptime");}
 String system()throws Exception{return shell("getprop ro.build.version.release; getprop ro.product.manufacturer; getprop ro.product.model; getprop ro.product.cpu.abi");}
 String internetLatency()throws Exception{return shell("ping -c 5 -W 2 1.1.1.1");}
 String speedTest()throws Exception{
  if(!shell("command -v curl").startsWith("/"))return "Teste de velocidade indisponível neste firmware: curl não está instalado. Nenhum valor simulado. / Speed test unavailable on this firmware.";
  String down=shell("curl --silent --show-error --fail --max-time 12 -o /dev/null -w '%{speed_download}' 'https://speed.cloudflare.com/__down?bytes=5000000'");
  String up=shell("head -c 1000000 /dev/zero | curl --silent --show-error --fail --max-time 12 -o /dev/null -w '%{speed_upload}' -X POST --data-binary @- 'https://speed.cloudflare.com/__up'");
  String ping=internetLatency();return ConnectionQuality.summary(down,up,ping);
 }
 String appProcesses()throws Exception{return shell("dumpsys activity processes | head -100");}
 String installedPackages()throws Exception{return shell("pm list packages");}
 String disabledPackages()throws Exception{return shell("pm list packages -3 -d");}
 private boolean inList(String list,String pkg){for(String line:list.split("\\r?\\n"))if(line.trim().equals("package:"+pkg))return true;return false;}
 private void checkUserApp(String pkg)throws Exception{
  if(!pkg.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+")||pkg.equals("com.angel.home")||!inList(apps(),pkg))throw new IOException("Somente apps de terceiros podem ser modificados.");
  String home=shell("cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME");
  String input=shell("settings get secure default_input_method"),accessibility=shell("settings get secure enabled_accessibility_services"),vpn=shell("settings get secure always_on_vpn_app");
  if(!home.contains("/")||home.contains(pkg+"/")||input.contains(pkg+"/")||accessibility.contains(pkg+"/")||vpn.equals(pkg))throw new IOException("Aplicativo protegido ou estado não verificado.");
  String current=shell("dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity'");if(!current.contains("/")||current.contains(pkg+"/"))throw new IOException("Aplicativo em uso ou estado desconhecido; interrompa a reprodução primeiro.");
 }
 String pauseUserApp(String pkg)throws Exception{checkUserApp(pkg);return shell("am force-stop "+pkg);}
 void verifyDisableCandidate(String pkg)throws Exception{checkUserApp(pkg);if(inList(disabledPackages(),pkg))throw new IOException("Aplicativo já desativado");}
 String disableUserApp(String pkg)throws Exception{verifyDisableCandidate(pkg);String result=shell("pm disable-user --user 0 "+pkg);if(!inList(disabledPackages(),pkg))throw new IOException("Desativação não confirmada: "+result);return result;}
 String restoreUserApp(String pkg)throws Exception{if(!pkg.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+")||!inList(apps(),pkg)||!inList(disabledPackages(),pkg))throw new IOException("Aplicativo não está desativado");String result=shell("pm enable --user 0 "+pkg);if(inList(disabledPackages(),pkg))throw new IOException("Restauração não confirmada: "+result);return result;}
 String appSettings(String pkg)throws Exception{if(!pkg.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+"))throw new IOException("Aplicativo inválido");boolean found=false;for(String line:installedPackages().split("\\r?\\n"))if(line.equals("package:"+pkg)){found=true;break;}if(!found)throw new IOException("Aplicativo não instalado");return shell("am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:"+pkg);}
 String homeSettings()throws Exception{return shell("am start -a android.settings.HOME_SETTINGS");}
 String selectLauncherTheme(int theme)throws Exception{if(theme<0||theme>6)throw new IOException("Tema inválido");return shell("am start -n com.angel.home/.HomeActivity --ei theme "+theme);}
 String storageSettings()throws Exception{return shell("am start -a android.settings.INTERNAL_STORAGE_SETTINGS");}
 String restart()throws Exception{if(shared!=null){shared.restart();return "OK";}return shell("reboot");}
 String animation(int i)throws Exception{return shell("settings get global "+setting(i));}
 private String setting(int i){return new String[]{"window_animation_scale","transition_animation_scale","animator_duration_scale"}[i];}
 String setAnimation(int i,String v)throws Exception{if(!v.matches("(?:[0-9]+(?:\\.[0-9]+)?|null)"))throw new IOException("Valor inválido");return shell(v.equals("null")?"settings delete global "+setting(i):"settings put global "+setting(i)+" "+v);}
 void installLauncher(InputStream apk)throws Exception{if(shared!=null){shared.install(apk);return;}if(!isActive())throw new IOException("SESSION_LOST");if(modern!=null&&modern.isConnected()){try(io.github.muntashirakon.adb.AdbStream stream=modern.openStream("sync:");InputStream reply=stream.openInputStream();OutputStream data=stream.openOutputStream()){syncRecord(data,"SEND",utf("/data/local/tmp/angel-home.apk,33188"));byte[] buf=new byte[32768];int n;while((n=apk.read(buf))!=-1)syncRecord(data,"DATA",java.util.Arrays.copyOf(buf,n));ByteBuffer done=ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);done.put(utf("DONE")).putInt((int)(System.currentTimeMillis()/1000));data.write(done.array());data.flush();byte[] result=new byte[8];new DataInputStream(reply).readFully(result);if(!new String(result,0,4).equals("OKAY"))throw new IOException("Falha ao enviar launcher");}}else{int local=next++,remote=open("sync:",local);try {sync(local,remote,"SEND",utf("/data/local/tmp/angel-home.apk,33188"));byte[] buf=new byte[Math.min(max-8,32768)];int n;while((n=apk.read(buf))!=-1)sync(local,remote,"DATA",java.util.Arrays.copyOf(buf,n));ByteBuffer done=ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);done.put(utf("DONE")).putInt((int)(System.currentTimeMillis()/1000));write(local,remote,done.array());Packet p=read();if(p.cmd!=WRTE||p.data.length<4||!new String(p.data,0,4).equals("OKAY"))throw new IOException("Falha ao enviar launcher");send(OKAY,local,remote,new byte[0]);}finally{send(CLSE,local,remote,new byte[0]);Packet p=read();if(p.cmd!=CLSE)throw new IOException("Canal de instalação inválido");}}String result=shell("pm install -r /data/local/tmp/angel-home.apk");if(!result.contains("Success"))throw new IOException(result);}
 private void syncRecord(OutputStream out,String tag,byte[] data)throws IOException{ByteBuffer b=ByteBuffer.allocate(8+data.length).order(ByteOrder.LITTLE_ENDIAN);b.put(utf(tag)).putInt(data.length).put(data);out.write(b.array());}
 private void sync(int l,int r,String tag,byte[] data)throws Exception{ByteBuffer b=ByteBuffer.allocate(data.length+8).order(ByteOrder.LITTLE_ENDIAN);b.put(utf(tag)).putInt(data.length).put(data);write(l,r,b.array());}
 private void write(int l,int r,byte[] data)throws Exception{send(WRTE,l,r,data);Packet p=read();if(p.cmd!=OKAY||p.b!=l)throw new IOException("Envio recusado");}
 public void close(){if(shared!=null){shared.close();return;}try{if(socket!=null)socket.close();}catch(Exception ignored){}try{if(modern!=null)modern.close();}catch(Exception ignored){}modern=null;socket=null;in=null;out=null;}
}
