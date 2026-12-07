package com.angel.optimizer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.function.BooleanSupplier;

/** Bounded response reader. Only a completed, read-only diagnostic may tolerate
 * the library's close notification after it has already delivered a full line. */
final class DiagnosticResponse {
    private static final int LIMIT=1024*1024;
    static String read(InputStream input,BooleanSupplier closed,boolean readOnly)throws IOException {
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] chunk=new byte[4096];
        try {
            int n;
            while((n=input.read(chunk))!=-1){
                if(data.size()+n>LIMIT)throw new IOException("Resposta muito grande");
                if(n>0)data.write(chunk,0,n);
            }
        } catch(IOException e){
            byte[] received=data.toByteArray();
            if(!readOnly||!closed.getAsBoolean()||!"Stream closed.".equals(e.getMessage())||received.length==0||received[received.length-1]!='\n')throw e;
        }
        return new String(data.toByteArray(),StandardCharsets.UTF_8).trim();
    }
}
