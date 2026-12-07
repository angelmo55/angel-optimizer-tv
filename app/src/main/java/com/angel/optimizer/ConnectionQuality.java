package com.angel.optimizer;

import java.util.*;
import java.util.regex.*;

/** Conservative interpretation of actual samples; never substitutes fake measurements. */
final class ConnectionQuality {
 static double mbps(String value){try{double speed=Double.parseDouble(value.trim())*8/1000000;return Double.isFinite(speed)&&speed>0?speed:Double.NaN;}catch(Exception e){return Double.NaN;}}
 static double[] latency(String value){Matcher m=Pattern.compile("time[=<]([0-9.]+)\\s*ms").matcher(value);ArrayList<Double> samples=new ArrayList<>();while(m.find())samples.add(Double.parseDouble(m.group(1)));if(samples.isEmpty())return new double[]{Double.NaN,Double.NaN,0};double sum=0,delta=0;for(int i=0;i<samples.size();i++){sum+=samples.get(i);if(i>0)delta+=Math.abs(samples.get(i)-samples.get(i-1));}return new double[]{sum/samples.size(),samples.size()>1?delta/(samples.size()-1):Double.NaN,samples.size()};}
 static String estimate(double down){if(!Double.isFinite(down))return "indisponível";return down>=25?"4K / UHD (estimativa)":down>=8?"Full HD (estimativa)":down>=5?"HD (estimativa)":"conexão limitada";}
 static String format(double n){return Double.isFinite(n)?String.format(Locale.ROOT,"%.1f",n):"—";}
 static String summary(String downText,String upText,String ping){double down=mbps(downText),up=mbps(upText);double[] l=latency(ping);String gaming=l[2]<4?"dados insuficientes":l[0]<50&&l[1]<15?"latência baixa (estimativa)":"latência variável ou elevada";return "Download: "+format(down)+" Mb/s\nUpload: "+format(up)+" Mb/s\nPing: "+format(l[0])+" ms\nJitter: "+format(l[1])+" ms\nAmostras: "+(int)l[2]+"/5\nStreaming: "+estimate(down)+"\nGaming: "+gaming+"\n\nTeste de amostra única. Não garante qualidade de reprodução.\n"+ping;}
}
