package com.angel.optimizer;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Handler;
import android.os.Looper;
import java.util.*;

/** Discovers only services deliberately advertised by devices on the local network.
 * No address guessing, port scanning, connection or authorization is performed here. */
final class LocalTvDiscovery {
    static final String CAST="_googlecast._tcp.", LEGACY="_adb._tcp.", SECURE="_adb-tls-connect._tcp.", PAIR="_adb-tls-pairing._tcp.";
    interface Listener { void updated(List<Entry> entries, boolean searching); }
    static final class Entry {
        final NsdServiceInfo service; final String type;
        Entry(NsdServiceInfo service,String type){this.service=service;this.type=type;}
        String name(){return service.getServiceName();}
        String displayName(){if(CAST.equals(type))return name().replaceFirst("-[0-9a-fA-F]{24,}$","");return name();}
        boolean canConnect(){return !CAST.equals(type);}
    }
    private final NsdManager manager;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Map<String,Entry> entries=new LinkedHashMap<>();
    private final List<NsdManager.DiscoveryListener> listeners=new ArrayList<>();
    private Listener callback; private int generation; private boolean searching;
    LocalTvDiscovery(Context context){manager=(NsdManager)context.getSystemService(Context.NSD_SERVICE);}
    void start(Listener callback){stop();this.callback=callback;entries.clear();searching=true;int run=++generation;emit();for(String kind:new String[]{CAST,LEGACY,SECURE}){
        NsdManager.DiscoveryListener listener=new NsdManager.DiscoveryListener(){
            public void onDiscoveryStarted(String s){} public void onDiscoveryStopped(String s){}
            public void onStartDiscoveryFailed(String s,int error){} public void onStopDiscoveryFailed(String s,int error){}
            public void onServiceFound(NsdServiceInfo s){main.post(()->{if(run==generation){entries.put(kind+"|"+s.getServiceName(),new Entry(s,kind));emit();}});}
            public void onServiceLost(NsdServiceInfo s){main.post(()->{if(run==generation){entries.remove(kind+"|"+s.getServiceName());emit();}});}
        };listeners.add(listener);try{manager.discoverServices(kind,NsdManager.PROTOCOL_DNS_SD,listener);}catch(RuntimeException ignored){}
    }main.postDelayed(()->{if(run==generation){searching=false;emit();stopListeners();}},9000);}
    private void emit(){if(callback!=null)callback.updated(new ArrayList<>(entries.values()),searching);}
    private void stopListeners(){for(NsdManager.DiscoveryListener l:listeners)try{manager.stopServiceDiscovery(l);}catch(RuntimeException ignored){}listeners.clear();}
    void stop(){generation++;stopListeners();callback=null;searching=false;}
    void resolve(Entry entry,java.util.function.Consumer<NsdServiceInfo> success,Runnable failure){if(!entry.canConnect()){failure.run();return;}try{manager.resolveService(entry.service,new NsdManager.ResolveListener(){public void onResolveFailed(NsdServiceInfo s,int error){main.post(failure);}public void onServiceResolved(NsdServiceInfo s){main.post(()->success.accept(s));}});}catch(RuntimeException e){main.post(failure);}}
    /** Only started after the owner chooses the pairing option. No automatic pairing. */
    void findPairing(java.util.function.Consumer<List<Entry>> result){final Map<String,Entry> found=new LinkedHashMap<>();final NsdManager.DiscoveryListener l=new NsdManager.DiscoveryListener(){public void onDiscoveryStarted(String s){}public void onDiscoveryStopped(String s){}public void onStartDiscoveryFailed(String s,int error){}public void onStopDiscoveryFailed(String s,int error){}public void onServiceFound(NsdServiceInfo s){main.post(()->found.put(s.getServiceName(),new Entry(s,PAIR)));}public void onServiceLost(NsdServiceInfo s){main.post(()->found.remove(s.getServiceName()));}};listeners.add(l);try{manager.discoverServices(PAIR,NsdManager.PROTOCOL_DNS_SD,l);}catch(RuntimeException e){listeners.remove(l);result.accept(Collections.emptyList());return;}main.postDelayed(()->{try{manager.stopServiceDiscovery(l);}catch(RuntimeException ignored){}listeners.remove(l);result.accept(new ArrayList<>(found.values()));},5000);}
}
