package com.angel.optimizer;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class DiagnosticResponseTest {
    static InputStream closing(String value){return new InputStream(){final byte[] bytes=value.getBytes(StandardCharsets.UTF_8);int i=0;public int read()throws IOException{if(i==bytes.length)throw new IOException("Stream closed.");return bytes[i++]&255;}public int read(byte[] b,int off,int len)throws IOException{if(i==bytes.length)throw new IOException("Stream closed.");int n=Math.min(len,bytes.length-i);System.arraycopy(bytes,i,b,off,n);i+=n;return n;}};}
    public static void main(String[] args)throws Exception{
        if(!"model".equals(DiagnosticResponse.read(closing("model\n"),()->true,true)))throw new AssertionError("closed after diagnostic");
        if(!"model".equals(DiagnosticResponse.read(new ByteArrayInputStream("model\n".getBytes(StandardCharsets.UTF_8)),()->true,true)))throw new AssertionError("EOF");
        expectFailure("",true,true);expectFailure("truncated",true,true);expectFailure("model\n",false,true);expectFailure("model\n",true,false);
        System.out.println("DiagnosticResponse: all checks passed");
    }
    static void expectFailure(String s,boolean closed,boolean readOnly)throws Exception{try{DiagnosticResponse.read(closing(s),()->closed,readOnly);throw new AssertionError("unexpected success");}catch(IOException expected){}}
}
