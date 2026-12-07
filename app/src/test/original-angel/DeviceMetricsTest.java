package com.angel.optimizer;
public class DeviceMetricsTest {
 public static void main(String[] args){
  DeviceMetrics.Usage mem=DeviceMetrics.memory("MemTotal: 1960000 kB\nMemAvailable: 560000 kB\n");check(mem.used==1400000&&mem.percent()==71,"memory");check(DeviceMetrics.memory("not available").percent()==-1,"missing memory");
  DeviceMetrics.Usage d=DeviceMetrics.disk("Filesystem 1K-blocks Used Available Use% Mounted on\n/dev/block/dm-58 27174912 5183264 21860576 20% /data/user/0\n");check(d.used==5183264&&d.percent()==19,"disk");
  check(DeviceMetrics.cpu("cpu 100 0 50 1000 0 0 0 0","cpu 130 0 70 1050 0 0 0 0")==50,"cpu");
  String input="Total RSS by process:\n 999K: ignored (pid 3)\nTotal PSS by process:\n 2,048K: small (pid 1)\n 120,000K: com.example (pid 2 / activities)\nTotal PSS by OOM adjustment:\n";java.util.List<DeviceMetrics.Process> p=DeviceMetrics.rankedPss(input);check(p.size()==2&&p.get(0).kib==120000&&p.get(0).name.equals("com.example"),"ranked PSS");check(DeviceMetrics.rankedPss("Total PSS by process:\n 20K: foo (pid 1)").isEmpty(),"truncated data rejected");System.out.println("DeviceMetrics: all checks passed");
 }
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
}
