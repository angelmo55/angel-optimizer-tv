package com.angel.optimizer;

import android.content.Context;
import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import io.github.muntashirakon.adb.AdbStream;
import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.*;
import java.math.BigInteger;
import java.util.Date;
import java.util.concurrent.TimeUnit;
import org.bouncycastle.asn1.*;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.*;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;

/** Standard ADB transport, with explicit pairing and local-address validation. */
final class AuthorizedTransport extends AbsAdbConnectionManager {
 private final PrivateKey key;
 private final Certificate cert;
 AuthorizedTransport(Context context) throws Exception {
  File f=new File(context.getFilesDir(),"paired-identity.bin");
  if(f.isFile()) {try(DataInputStream in=new DataInputStream(new FileInputStream(f))){int n=in.readInt();if(n<1||n>8192)throw new IOException("Invalid private key");byte[] priv=new byte[n];in.readFully(priv);n=in.readInt();if(n<1||n>16384)throw new IOException("Invalid certificate");byte[] signed=new byte[n];in.readFully(signed);key=KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(priv));cert=CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(signed));}}
  else {KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA");generator.initialize(2048);KeyPair pair=generator.generateKeyPair();key=pair.getPrivate();cert=certificate(pair);try(DataOutputStream out=new DataOutputStream(new FileOutputStream(f))){byte[] p=key.getEncoded(),c=cert.getEncoded();out.writeInt(p.length);out.write(p);out.writeInt(c.length);out.write(c);}}
  setApi(30);setTimeout(60,TimeUnit.SECONDS);
 }
 private static Certificate certificate(KeyPair pair)throws Exception {
  AlgorithmIdentifier alg=new AlgorithmIdentifier(PKCSObjectIdentifiers.sha256WithRSAEncryption,DERNull.INSTANCE);X500Name name=new X500Name("CN=Angel Optimizer TV");long now=System.currentTimeMillis();V3TBSCertificateGenerator generator=new V3TBSCertificateGenerator();generator.setSerialNumber(new ASN1Integer(new BigInteger(128,new SecureRandom()).abs().add(BigInteger.ONE)));generator.setSignature(alg);generator.setIssuer(name);generator.setSubject(name);generator.setStartDate(new Time(new Date(now-86400000L)));generator.setEndDate(new Time(new Date(now+315360000000L)));generator.setSubjectPublicKeyInfo(SubjectPublicKeyInfo.getInstance(pair.getPublic().getEncoded()));TBSCertificate body=generator.generateTBSCertificate();Signature signer=Signature.getInstance("SHA256withRSA");signer.initSign(pair.getPrivate());signer.update(body.getEncoded());ASN1EncodableVector fields=new ASN1EncodableVector();fields.add(body);fields.add(alg);fields.add(new DERBitString(signer.sign()));return CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(new DERSequence(fields).getEncoded()));
 }
 @Override protected PrivateKey getPrivateKey(){return key;}
 @Override protected Certificate getCertificate(){return cert;}
 @Override protected String getDeviceName(){return "Angel Optimizer TV";}
 static String localAddress(String host)throws Exception {InetAddress addr=InetAddress.getByName(host);if(!addr.isSiteLocalAddress()&&!addr.isLinkLocalAddress())throw new IOException("Use o endereço local da sua TV");return addr.getHostAddress();}
 boolean pairLocal(String host,int port,String code)throws Exception {if(!code.matches("[0-9]{6}"))throw new IOException("Código inválido");return pair(localAddress(host),port,code);}
 void connectLocal(String host,int port)throws Exception {if(!connect(localAddress(host),port))throw new IOException("TV não conectada");}
 String readService(String approved)throws Exception {boolean diagnostic=approved.equals("getprop ro.product.model")||approved.equals("settings get secure android_id")||approved.equals("cat /proc/meminfo")||approved.equals("cat /proc/stat")||approved.equals("df -k /data")||approved.equals("dumpsys meminfo")||approved.equals("pm list packages")||approved.equals("pm list packages -3")||approved.equals("dumpsys activity processes | head -100")||approved.equals("dumpsys wifi | head -60")||approved.equals("dumpsys thermalservice | head -60")||approved.equals("cat /proc/uptime")||approved.equals("getprop ro.build.version.release; getprop ro.product.manufacturer; getprop ro.product.model; getprop ro.product.cpu.abi");try(AdbStream stream=openStream("shell:"+approved);InputStream in=stream.openInputStream()){return DiagnosticResponse.read(in,stream::isClosed,diagnostic);}}
}
