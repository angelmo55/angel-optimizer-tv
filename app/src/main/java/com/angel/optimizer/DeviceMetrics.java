package com.angel.optimizer;

import java.util.*;
import java.util.regex.*;

/** Pure parsers for the existing read-only Android diagnostic responses. */
final class DeviceMetrics {
    static final class Usage { final long total,used,available; Usage(long total,long used){this(total,used,total<0?-1:total-used);} Usage(long total,long used,long available){this.total=total;this.used=used;this.available=available;} int percent(){return total>0?(int)Math.round(100.0*used/total):-1;} }
    static final class Process {final String name;final long kib;Process(String name,long kib){this.name=name;this.kib=kib;}}
    static Usage memory(String raw){long total=field(raw,"MemTotal"),free=field(raw,"MemAvailable");return total>0&&free>=0&&free<=total?new Usage(total,total-free):new Usage(-1,-1);}
    private static long field(String s,String k){Matcher m=Pattern.compile("(?m)^"+k+":\\s+(\\d+)\\s*kB").matcher(s);try{return m.find()?Long.parseLong(m.group(1)):-1;}catch(NumberFormatException e){return -1;}}
    static Usage disk(String raw){for(String l:raw.split("\\r?\\n")){String[] a=l.trim().split("\\s+");if(a.length<6||!a[a.length-1].startsWith("/data"))continue;try{long total=Long.parseLong(a[1]),used=Long.parseLong(a[2]),available=Long.parseLong(a[3]);if(total>0&&used>=0&&used<=total&&available>=0&&available<=total-used)return new Usage(total,used,available);}catch(NumberFormatException ignored){}}return new Usage(-1,-1);}
    static int cpu(String before,String after){long[] a=cpuCounters(before),b=cpuCounters(after);if(a==null||b==null)return -1;long total=b[0]-a[0],idle=b[1]-a[1];return total>0&&idle>=0&&idle<=total?(int)Math.round((total-idle)*100.0/total):-1;}
    private static long[] cpuCounters(String raw){for(String line:raw.split("\\r?\\n")){String[] a=line.trim().split("\\s+");if(a.length<5||!a[0].equals("cpu"))continue;try{long total=0,idle=0;for(int i=1;i<Math.min(9,a.length);i++){long n=Long.parseLong(a[i]);if(n<0)return null;total+=n;if(i==4||i==5)idle+=n;}return new long[]{total,idle};}catch(NumberFormatException e){return null;}}return null;}
    /** PSS apportions shared pages. Only parse a complete per-process PSS section. */
    static List<Process> rankedPss(String text){List<Process> list=new ArrayList<>();boolean found=false,complete=false;Pattern row=Pattern.compile("^\\s*([0-9,]+)K:\\s+(.+?)\\s+\\(pid\\s+\\d+(?:[^)]*)\\)\\s*$");for(String l:text.split("\\r?\\n")){String s=l.trim();if(s.equals("Total PSS by process:")){found=true;continue;}if(!found)continue;if(s.startsWith("Total PSS by ")&&!s.equals("Total PSS by process:")){complete=true;break;}Matcher m=row.matcher(l);if(m.matches())try{long kib=Long.parseLong(m.group(1).replace(",",""));if(kib>=0)list.add(new Process(m.group(2),kib));}catch(NumberFormatException ignored){}}if(!complete)return Collections.emptyList();list.sort((a,b)->Long.compare(b.kib,a.kib));return list;}
}
