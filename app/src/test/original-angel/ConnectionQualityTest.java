package com.angel.optimizer;
public class ConnectionQualityTest {
 public static void main(String[] args){
  check(ConnectionQuality.mbps("1250000")==10,"mbps");
  check(Double.isNaN(ConnectionQuality.mbps("error")),"invalid result");
  double[] values=ConnectionQuality.latency("64 bytes time=10 ms\n64 bytes time=20 ms\n64 bytes time=15 ms");
  check(values[0]==15&&values[1]==7.5&&values[2]==3,"latency and jitter");
  check(Double.isNaN(ConnectionQuality.latency("100% packet loss")[0]),"packet loss");
  check(ConnectionQuality.estimate(30).contains("4K"),"streaming estimate");
  check(ConnectionQuality.summary("fail","fail","nothing").contains("Download: —"),"unavailable is not fabricated");
  System.out.println("ConnectionQuality: all checks passed");
 }
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
}
