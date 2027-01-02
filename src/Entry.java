package local.band.xiaoaitest;
import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.util.List;
import android.os.*;
import android.content.*;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import static de.robv.android.xposed.XposedHelpers.*;

// Version-pinned experiment. No replay or timeout retry.
public final class Entry implements IXposedHookLoadPackage {
 static final String ROOT="com.xiaomi.fitness.aivs.";
 static void log(String s){
  try{
   String line="1.6.10 "+(phone?"voice":"health")+" "+Journal.session+" "+generation+" "+Journal.format(s);
   android.util.Log.println(line.contains(" ERROR ")?6:line.contains(" WARN ")?5:4,"BandAiProbe",line);
   Context c=context;if(c==null)return;
   java.io.File f=new java.io.File(c.getNoBackupFilesDir(),"bandai-events.log");
   long now=System.currentTimeMillis();Journal.worker.execute(()->Journal.append(f,line,now));
  }catch(Throwable ignored){}
 }
 static Handler main;
 static boolean phone;
 static final String ACTION="local.band.xiaoaitest.query7", UNKNOWN="执行结果未知";
 static Object bridge;
 static Context context;
 static final ThreadLocal<Boolean> marked=new ThreadLocal<>();
 static String session="",query;
 static boolean nativeSeen,submitted;
 static volatile long generation;
 static final class Request {
  String pendingId=""; boolean directMusic;
  final java.util.ArrayList<Runnable> deferred=new java.util.ArrayList<>();
  int checks;
  int channel,previews;long lastPart;String emitted="";
  final String text; final ResultReceiver receiver;
  volatile long quietUntil;volatile boolean entered;volatile int stages;final java.util.HashSet<String> ids=new java.util.HashSet<>();StringBuilder[] buffers=new StringBuilder[6];String[] snapshots=new String[6];volatile String streamId="";String engine;boolean conflict;StringBuilder chunks=new StringBuilder();int sequence;Runnable flush;final long deadline;
  Request(String q,ResultReceiver r,long d){deadline=d;text=q;receiver=r;}
 }
 static volatile Request waiting;
 static void report(ResultReceiver r,String text){
  Bundle out=new Bundle();out.putString("answer",text);r.send(text==null?-1:0,out);
 }
 static void answer(Request token,String text){
  synchronized(token){
   if(waiting!=token)return;

   if(text!=null&&token.channel!=0&&!text.startsWith(token.emitted)){
    String same=token.buffers[token.channel].toString().trim();
    text=(same.startsWith(token.emitted)?same:token.emitted)+(text.endsWith("…")?"…":"");
   }
   waiting=null;main.removeCallbacksAndMessages(token);
   if(SystemClock.elapsedRealtime()>=token.deadline)text=null;
  }
  Bundle summary=new Bundle();summary.putString("answer",text);
  summary.putInt("stages",token.stages);
  token.receiver.send(text==null?-1:0,summary);
 }
 static void runQuery(ClassLoader cl,Request token){
  long remaining=token.deadline-SystemClock.elapsedRealtime();
  if(remaining<=0){report(token.receiver,null);return;}
  if(waiting!=null&&SystemClock.elapsedRealtime()>=waiting.deadline)answer(waiting,null);
  if(waiting!=null){report(token.receiver,"上一条还在处理，本次未提交");return;}
  waiting=token;
  main.postDelayed(()->{synchronized(token){
   String partial=token.chunks.toString().trim();
   answer(token,partial.isEmpty()?null:partial+"…");
  }},token,Math.min(remaining-1,10700));
  try{
   Object builder=newInstance(findClass("x51.m0$e",cl));
   callMethod(builder,"setQuery",token.text);
   callMethod(builder,"setFrom","com.miui.voiceassist.third_app_aidl&&com.mi.health");
   callMethod(builder,"setIntentAction","com.miui.voiceassist.aidl_query");
   callMethod(builder,"setIsCloseMic",true);
   callMethod(builder,"setTtsConfig",getStaticObjectField(findClass("x51.m0$f",cl),"DISABLE_TTS"));
   Object params=callMethod(builder,"build");
   submitting.set(token);
   try{callStaticMethod(findClass("x51.m0",cl),"startServiceQuery",params);}
   finally{submitting.remove();}
  }catch(Throwable e){log("nlp-error "+e.getClass().getSimpleName());answer(token,null);}
 }
 static void collect(Request r,int rank,String piece,boolean delta){
  if(piece==null||piece.isEmpty())return;
  if(piece.length()>32768)piece=piece.substring(0,32768);
  if(delta){
   StringBuilder b=r.buffers[rank];
   if(b==null)r.buffers[rank]=b=new StringBuilder();
   if(b.length()<32768){
    if(piece.length()>b.length()&&b.length()>3&&piece.startsWith(b.toString()))b.setLength(0);
    b.append(piece);
   }
  }else if(r.snapshots[rank]==null||piece.length()>=r.snapshots[rank].length())r.snapshots[rank]=piece;
  String chosen="";
  for(int k:new int[]{3,5,4,2,1}){
   String a=r.snapshots[k],b=r.buffers[k]==null?null:r.buffers[k].toString();
   String t=b==null||(a!=null&&a.length()>=b.length())?a:b;
   if(t!=null&&t.length()>chosen.length())chosen=t;
  }
  r.chunks.setLength(0);r.chunks.append(chosen);
 }
 static void publish(Request r){
  if(!r.entered||r.conflict||waiting!=r||r.directMusic)return;
  long now=SystemClock.elapsedRealtime();
  // Each 256 packet replaces the entire text. Stop intermediate redraws
  // once there's enough text to scroll. The final reply bypasses this gate.
  if(now>=r.deadline||r.previews>=2||r.emitted.length()>=72||
     (r.previews>0&&now-r.lastPart<1300))return;
  int k=r.channel;
  if(k==0)k=r.buffers[3]!=null?3:4;
  if(r.buffers[k]==null)return;
  String t=r.buffers[k].toString().trim();
  if(r.previews>0&&t.length()-r.emitted.length()<36)return;
  if(t.length()<12||t.length()>850||!t.startsWith(r.emitted)||t.equals(r.emitted)
    ||Character.isHighSurrogate(t.charAt(t.length()-1))||norm(t).equals(norm(r.text)))return;
  try{
   Bundle b=new Bundle();b.putString("part",t);r.receiver.send(3,b);
   r.channel=k;r.lastPart=now;r.emitted=t;r.previews++;
  }catch(Throwable e){log("stream-error");}
 }
 static String fit(String value,int limit){
  if(value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=limit)return value;
  int i=0,n=3;
  while(i<value.length()){
   int cp=value.codePointAt(i);n+=cp<128?1:cp<2048?2:cp<65536?3:4;
   if(n>limit)break;
   i+=Character.charCount(cp);
  }
  return value.substring(0,i)+"…";
 }
 static String norm(String t){return t==null?"":t.replaceAll("[，。？！?!\\s]","");}
 static String dialogOf(Object item){
  try{Object opt=callMethod(item,"getDialogId");
   if((Boolean)callMethod(opt,"isPresent"))return (String)callMethod(opt,"get");
  }catch(Throwable ignored){}
  return "";
 }
 static final ThreadLocal<Request> submitting=new ThreadLocal<>();
 static boolean belongs(ClassLoader cl,Request r,String id){
  if(id==null||id.isEmpty())return false;
  if(r.ids.contains(id))return true;
  if(!r.entered)return false;
  try{
   Object info=callStaticMethod(findClass("p31.y0",cl),"getQueryInfo",id);
   if(info==null||!id.equals(callMethod(info,"getDialogId"))||
      !norm(r.text).equals(norm((String)callMethod(info,"getQueryText"))))return false;
   r.ids.add(id);r.stages|=64;return true;
  }catch(Throwable ignored){return false;}
 }
 static void checkDeferred(ClassLoader cl,Request r){
  synchronized(r){
   if(waiting!=r||r.conflict||!r.entered||SystemClock.elapsedRealtime()>=r.deadline)return;
   try{
    boolean match=belongs(cl,r,r.pendingId);
    if(!match){
     Object ui=callStaticMethod(findClass("com.xiaomi.voiceassistant.UiManager",cl),"getInstance",context);
     match=norm(r.text).equals(norm((String)callMethod(ui,"getLastQuery")));
    }
    if(match){
     r.ids.add(r.pendingId);r.stages|=4096;r.pendingId="";r.checks=3;
     for(Runnable task:r.deferred)task.run();
     r.deferred.clear();r.pendingId="";
    }else if(++r.checks<3)main.postDelayed(()->checkDeferred(cl,r),r,250);
    else {r.deferred.clear();r.pendingId="";r.stages|=8192;}
   }catch(Throwable e){r.deferred.clear();r.pendingId="";r.stages|=16384;}
  }
 }
 static void receive(ClassLoader cl,Request r,String engine,Object[] items,boolean flow){
  if(r==null||items==null||SystemClock.elapsedRealtime()>=r.deadline)return;
  synchronized(r){
   if(waiting!=r)return;
   r.stages|=flow?8:4;
   try{
    boolean paired=false;
    for(Object item:items){
     if(item==null||!"Template.Query".equals(callMethod(item,"getFullName")))continue;
     String q=(String)callMethod(callMethod(item,"getPayload"),"getText");
     if(!norm(r.text).equals(norm(q))){r.stages|=512;r.conflict=true;return;}
     paired=true;r.stages|=32;r.engine=engine;
     String id=dialogOf(item);
     if(id!=null&&!id.isEmpty()){r.streamId=id;r.ids.add(id);}
    }
    StringBuilder speech=new StringBuilder(),card=new StringBuilder();
    String best=null;int score=0;
    for(Object item:items){
     if(item==null)continue;
     String name=(String)callMethod(item,"getFullName");
     int rank="Template.General".equals(name)?5:"SpeechSynthesizer.SpeakStream".equals(name)?4:"Template.ToastStream".equals(name)?3:"SpeechSynthesizer.Speak".equals(name)?2:"Template.Toast".equals(name)?1:0;
     if(rank==0)continue;
     String id=dialogOf(item);
     if(!r.pendingId.isEmpty()&&r.pendingId.equals(id)){
      if(!r.conflict&&r.engine.equals(engine)&&r.deferred.size()<256)r.deferred.add(()->receive(cl,r,engine,new Object[]{item},flow));
      continue;
     }
     if(!belongs(cl,r,id)){
      r.stages|=128;
      if(!r.entered||r.conflict||r.engine==null||!r.engine.equals(engine))continue;
      // A follow-up skill can obtain a new dialog id without a new user utterance.
      if(!paired){
       Object ui=callStaticMethod(findClass("com.xiaomi.voiceassistant.UiManager",cl),"getInstance",context);
       String current=(String)callMethod(ui,"getLastQuery");
       if(!norm(r.text).equals(norm(current))){
        r.stages|=1024;
        if(current==null||current.trim().isEmpty())r.stages|=32768;
        if(id!=null&&!id.isEmpty()&&r.pendingId.isEmpty()&&r.checks==0){
         r.pendingId=id;
         r.deferred.add(()->receive(cl,r,engine,new Object[]{item},flow));
         main.postDelayed(()->checkDeferred(cl,r),r,120);
        }
        continue;
       }
      }
      if(id!=null&&!id.isEmpty())r.ids.add(id);
      r.stages|=2048;
     }
     String t=(String)callMethod(callMethod(item,"getPayload"),rank==3?"getMarkdownText":"getText");
     if(t==null||t.isEmpty())continue;
     r.stages|=256;
     if(rank==4)speech.append(t);
     else if(rank==3)card.append(t);
     else if(rank>score){best=t;score=rank;}
    }
    if(best!=null)collect(r,score,best,false);
    if(speech.length()>0)collect(r,4,speech.toString(),flow);
    if(card.length()>0)collect(r,3,card.toString(),flow);
    if(best==null&&speech.length()==0&&card.length()==0)return;
    boolean streaming=r.buffers[3]!=null||r.buffers[4]!=null;
    if(flow&&streaming)publish(r);
    if(r.flush!=null)main.removeCallbacks(r.flush);
    int seq=++r.sequence;
    r.flush=()->{synchronized(r){
     if(waiting!=r||r.sequence!=seq)return;
     String reply=r.chunks.toString().trim();
     if(!reply.isEmpty())answer(r,reply);
    }};
    main.postDelayed(r.flush,r,streaming?1100:650);
   }catch(Throwable e){log("read-error "+e.getClass().getSimpleName());}
  }
 }
 static void phoneInit(ClassLoader cl){
  try{
   Class<?> ui=findClass("com.xiaomi.voiceassistant.UiManager",cl);
   Class<?> ops=findClass("com.xiaomi.voiceassistant.instruction.base.OperationManager",cl);
   findAndHookMethod(ui,"start",Intent.class,new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam p){
     Request r=waiting;if(r==null)return;
     if(r.directMusic)return;
     Intent i=(Intent)p.args[0];
     r.entered=i!=null&&r.text.equals(i.getStringExtra("assist_query"))&&
      "com.miui.voiceassist.third_app_aidl&&com.mi.health".equals(i.getStringExtra("queryOrigin"));
     if(r.entered)r.stages|=2;
    }
   });
   XC_MethodHook reader=new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam p){
     Request r=waiting;if(r==null||!r.entered||p.args.length==0)return;
     r.stages|=16;
     try{
      Object manager=callStaticMethod(ui,"getInstance",context);
      String id=(String)callMethod(callStaticMethod(ops,"getInstance"),"getCurrentDialogId");
      int index=p.method.getName().equals("insertTtsAndCardOperationWithQuery")?1:0;
      if(index==1&&!norm(r.text).equals(norm((String)p.args[0])))return;
      synchronized(r){
       if(waiting!=r||r.conflict||!r.entered)return;
       if(belongs(cl,r,id))r.stages|=65536;
       else {
        if(!norm(r.text).equals(norm((String)callMethod(manager,"getLastQuery"))))return;
        if(!r.streamId.isEmpty()&&id!=null&&!id.isEmpty()&&!r.streamId.equals(id))return;
       }
      }
      if(!(p.args[index] instanceof String))return;
      String str=(String)p.args[index];
      if(str.trim().isEmpty()||norm(str).equals(norm(r.text))||str.trim().startsWith("{"))return;
      synchronized(r){
       if(waiting!=r||r.conflict||!r.entered)return;
       collect(r,2,str,false);
       if(r.flush==null){
        r.flush=()->{synchronized(r){if(waiting==r)answer(r,r.chunks.toString());}};
        main.postDelayed(r.flush,r,900);
       }
      }
     }catch(Throwable e){log("card-error "+e.getClass().getSimpleName());}
    }
   };
   XposedBridge.hookAllMethods(ui,"addTtsAndCard",reader);
   XposedBridge.hookAllMethods(ui,"replaceTts",reader);
   for(String method:new String[]{"sendTts","insertTtsAndCardOperationWithQuery","insertTtsAndCardOperation","cancelAndAddTts","handleTts","notifyUnlock"})
    XposedBridge.hookAllMethods(ops,method,reader);
  }catch(Throwable e){log("observer-error "+e.getClass().getSimpleName());}
  // Only the native assistant startup wake, never system or target activity locks.
  try{
   findAndHookMethod("com.xiaomi.voiceassistant.SpeechQueryService",cl,"f",findClass("com.xiaomi.voiceassistant.UiManager",cl),Intent.class,new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam p){
     Request r=waiting;
     if(r==null)return;
     Intent i=(Intent)p.args[1];
     if(i==null||!r.text.equals(i.getStringExtra("assist_query"))||
        !"com.miui.voiceassist.third_app_aidl&&com.mi.health".equals(i.getStringExtra("voice_assist_start_from_key")))return;
     r.stages|=1;r.quietUntil=Math.min(r.deadline,SystemClock.elapsedRealtime()+1300);
    }
   });
   findAndHookMethod("com.xiaomi.voiceassistant.ki",cl,"e",new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam p){
     Request r=waiting;
     if(r==null||SystemClock.elapsedRealtime()>=r.quietUntil)return;
     if(context.getSystemService(android.os.PowerManager.class).isInteractive())return;
     p.setResult(null);log("route-quiet");
    }
   });
  }catch(Throwable e){log("quiet-error "+e.getClass().getSimpleName());}
  findAndHookMethod("x51.m0",cl,"h",Intent.class,new XC_MethodHook(){
   protected void beforeHookedMethod(MethodHookParam p){
    Request r=submitting.get();
    if(r==null||waiting!=r)return;
    String actual=((Intent)p.args[0]).getStringExtra("assist_query");
    if(!r.text.equals(actual)){p.setResult(null);answer(r,"引擎文字不一致，未提交");return;}

    Bundle echo=new Bundle();echo.putString("input",actual);r.receiver.send(2,echo);
   }
  });
  findAndHookMethod("p31.g",cl,"onNlpResult",String.class,"[Lcom.xiaomi.ai.api.common.Instruction;",boolean.class,new XC_MethodHook(){
   protected void afterHookedMethod(MethodHookParam p){
    receive(cl,waiting,(String)p.args[0],(Object[])p.args[1],false);
   }
  });
  findAndHookMethod("mu1.e",cl,"sendAction",Bundle.class,new XC_MethodHook(){
   protected void beforeHookedMethod(MethodHookParam p){
    Bundle b=(Bundle)p.args[0];
    if(b==null||!PlayPolicy.accepts(ACTION,b.getString("action"),b.getString("query")))return;
    p.setResult(new Bundle());
    try{
     if(Binder.getCallingUid()!=context.getPackageManager().getPackageUid("com.mi.health",0))return;
     String text=b.getString("query");ResultReceiver r=b.getParcelable("reply");
     if(r==null||text==null||text.trim().isEmpty())return;
     if(!(Boolean)callMethod(p.thisObject,"f","query")){report(r,"请先在手机确认小爱隐私设置");return;}
     if(context.checkSelfPermission("android.permission.RECORD_AUDIO")!=0){report(r,"请检查小爱录音权限");return;}
     android.telecom.TelecomManager tm=context.getSystemService(android.telecom.TelecomManager.class);
     if(tm!=null&&context.checkSelfPermission("android.permission.READ_PHONE_STATE")==0&&tm.isInCall()){report(r,"通话中，未提交");return;}
     long deadline=b.getLong("deadline",SystemClock.elapsedRealtime()+13000);
     main.post(()->{
      Request request=new Request(text,r,deadline);
      if(!MusicResume.direct(request))runQuery(cl,request);
     });
     Bundle ack=new Bundle();ack.putBoolean("accepted",true);p.setResult(ack);
    }catch(Throwable e){log("accept-error "+e.getClass().getSimpleName());}
   }
  });
  XposedBridge.hookAllMethods(findClass("p31.g",cl),"onFlowableInstruction",new XC_MethodHook(){
   protected void afterHookedMethod(MethodHookParam p){
    if(waiting!=null&&p.args.length==3)receive(cl,waiting,(String)p.args[0],new Object[]{p.args[1]},true);
   }
  });
  log("phone-ready");
 }
 static Object reading;
 static volatile long lastDraw;
 static void cancelReading(){
  if(reading!=null)main.removeCallbacksAndMessages(reading);
  reading=null;
 }
 static synchronized void finishReading(Object key,Object obj,Object manager,Object current,Object end){
  if(reading!=key)return;
  reading=null;
  try{
   if(getObjectField(manager,"mEventSession")==current&&(Boolean)callMethod(manager,"hasSession")){
    callMethod(obj,"processDialogFinish",end);log("route-reading-end");
   }
  }catch(Throwable e){log("display-end-error");}
 }
 static void showText(Object obj,String text){
  Object service=callMethod(obj,"getAivsService");
  Object manager=callMethod(service,"getMSpeechRecognizerManager");
  Object current=getObjectField(manager,"mEventSession");
  ClassLoader cl=obj.getClass().getClassLoader();
  Class<?> type=findClass("s21",cl);
  Object end=newInstance(type);setIntField(end,"c",4);
  Object packet=newInstance(type),body=newInstance(findClass("n41",cl));
  setObjectField(body,"c",text);setIntField(packet,"c",256);setObjectField(packet,"f",body);
  Object key=new Object();cancelReading();reading=key;
  main.postDelayed(()->finishReading(key,obj,manager,current,end),key,text.length()>72?180000:30000);
  callMethod(service,"sendAivsInstruction",packet);
  lastDraw=SystemClock.elapsedRealtime();log("route-reading chars="+text.length());
 }
 static synchronized void progress(Flight f,String t){
  if(flight!=f||generation!=f.gen||t==null||!t.startsWith(f.shown)||t.equals(f.shown))return;
  long ms=SystemClock.elapsedRealtime()-f.start;
  if(ms>=13000)return;
  try{
   Object m=callMethod(callMethod(f.obj,"getAivsService"),"getMSpeechRecognizerManager");
   if(!Boolean.TRUE.equals(callMethod(m,"hasSession")))return;

   showText(f.obj,fit("【手机答案】"+t,2800));
   f.shown=t;log("route-part ms="+ms+" chars="+t.length());
  }catch(Throwable e){log("stream-send-error");}
 }
 static synchronized void startWaiting(Flight f,String text){
  if(flight!=f||generation!=f.gen)return;
  try{
   Object manager=callMethod(callMethod(f.obj,"getAivsService"),"getMSpeechRecognizerManager");
   if(!Boolean.TRUE.equals(callMethod(manager,"hasSession"))){clearFlight();return;}
   showText(f.obj,"等待回复中");cancelReading();log("route-wait");
  }catch(Throwable e){log("wait-error");}
  if(flight==f&&generation==f.gen)f.startLink(text);
 }
 static synchronized void begin(String id){
  if(id!=null&&!id.isEmpty()&&session.equals(id))return;
  cancelReading();clearFlight();
  generation++;session=id==null?"":id;query=null;nativeSeen=false;submitted=false;log("asr-start");
 }
 static void notifyFallback(String msg){
  try{
   android.app.NotificationManager nm=context.getSystemService(android.app.NotificationManager.class);
   if(!nm.areNotificationsEnabled()){log("notifications-disabled");return;}
   String id="bandai_fallback";
   nm.createNotificationChannel(new android.app.NotificationChannel(id,"手环小爱备用回答",android.app.NotificationManager.IMPORTANCE_DEFAULT));
   String value=msg==null?UNKNOWN:msg;
   android.app.Notification n=new android.app.Notification.Builder(context,id)
    .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("手环小爱")
    .setVisibility(android.app.Notification.VISIBILITY_PRIVATE).setContentText(value)
    .setStyle(new android.app.Notification.BigTextStyle().bigText(value)).setAutoCancel(true).setTimeoutAfter(90000).build();
   nm.notify("bandai",773,n);log("notification-posted");
  }catch(Throwable e){log("notification-unavailable");}
 }
 static synchronized void done(long gen,Object obj,String msg){
  if(gen!=generation){log("late-discarded");return;}
  Flight f=flight;
  if(f==null)return;
  long elapsed=SystemClock.elapsedRealtime()-f.start;
  if(elapsed>=13000)msg=null;
  generation++;clearFlight();
  log("finish "+(msg==null?"unknown":f.sent?"reply":"unsent")+" ms="+elapsed+" recovery="+f.recovery);
  try{
   try{
    Object manager=callMethod(callMethod(obj,"getAivsService"),"getMSpeechRecognizerManager");
    if(manager==null||Boolean.FALSE.equals(callMethod(manager,"hasSession"))){
     log("route-session-ended");notifyFallback(msg);return;
    }
   }catch(Throwable ignored){}
   String v=msg==null?UNKNOWN:"【手机答案】"+msg;
     if(!f.shown.isEmpty()){
      String tail=msg==null||!msg.startsWith(f.shown)?"…（回复未完成）":msg.substring(f.shown.length());
      if(!tail.isEmpty())showText(obj,fit("【手机答案】"+f.shown+tail,2800));log("route-stream-end chars="+tail.length());return;
     }
   if(msg!=null){
    String display=fit(v,2800);
    try{showText(obj,display);if(!display.equals(v))notifyFallback(msg);return;}
    catch(Throwable err){cancelReading();log("reading-error "+err.getClass().getSimpleName());v=fit(v,870);}
   }
   callMethod(getObjectField(obj,"replyCallback"),"onReply",msg==null?-1:0,v);
   log(msg==null?"unknown":"native-returned");
  }catch(Throwable e){log("display-error "+e.getClass().getSimpleName());notifyFallback(msg);}

 }
 static synchronized void handle(XC_MethodHook.MethodHookParam p){
  if(session.isEmpty())return;
  Object i=p.args[0];String name=(String)callMethod(i,"getFullName");
  Object opt=callMethod(i,"getDialogId");
  if(!(Boolean)callMethod(opt,"c")||!session.equals(callMethod(opt,"b")))return;
  if(name.equals("SpeechRecognizer.RecognizeResult")){
   Object payload=callMethod(i,"getPayload");
   if((Boolean)callMethod(payload,"isFinal")){
    List<?> results=(List<?>)callMethod(payload,"getResults");
    if(results!=null&&!results.isEmpty())query=(String)callMethod(results.get(0),"getText");
    log("final-text "+(query!=null));
   }
   return;
  }
  if(!name.equals("Dialog.Finish")){
   if(!name.startsWith("SpeechRecognizer.")&&!name.equals("System.TruncationNotification")){
    if(name.equals("Dialog.IllegalContent")){nativeSeen=true;query=null;return;}
    if(!name.startsWith("Dialog."))p.setResult(true);
   }
   return;
  }
  if(submitted){p.setResult(true);return;}
  if(nativeSeen||query==null||query.trim().isEmpty()){log("no-forward");return;}
  Object obj=p.thisObject;
  if(getObjectField(obj,"replyCallback")==null)return;
  final long gen=generation;final String text=query;query=null;
  setBooleanField(obj,"isSendQuery",true);p.setResult(true);submitted=true;
  Flight f=new Flight(gen,obj);flight=f;
  main.postDelayed(()->done(gen,obj,null),f,13000);
  main.postDelayed(()->startWaiting(f,text),f,0);
 }
 static Flight flight;
 static void clearFlight(){
  Flight f=flight;flight=null;query=null;
  if(f==null)return;
  main.removeCallbacksAndMessages(f);
  if(f.bound)try{context.unbindService(f);}catch(Throwable e){log("link-release-error");}
  try{setBooleanField(f.obj,"isSendQuery",false);}catch(Throwable e){log("reset-error");}
 }
 static final class Flight implements ServiceConnection {
  final long gen,start=SystemClock.elapsedRealtime(); final Object obj;
  boolean recovery,bound,sent;String pending;
  String shown="";
  Flight(long g,Object o){gen=g;obj=o;}
  void startLink(String text){
   synchronized(Entry.class){
    if(flight!=this)return;
    try{
     Object remote=getStaticObjectField(bridge.getClass(),"mQueryRequest");
     if(remote instanceof IInterface&&((IInterface)remote).asBinder().isBinderAlive()){
      send(remote,text);return;
     }
     if(SystemClock.elapsedRealtime()-start>=13000){done(gen,obj,null);return;}
     recovery=true;pending=text;
     Intent i=new Intent("xiaoai.intent.action.SPEECH_QUERY").setPackage("com.miui.voiceassist");
     bound=context.bindService(i,this,Context.BIND_AUTO_CREATE);
     if(!bound){fail();return;}
     main.postDelayed(()->{synchronized(Entry.class){if(!sent)fail();}},this,3000);
    }catch(Throwable e){log("link-error "+e.getClass().getSimpleName());fail();}
   }
  }
  void fail(){synchronized(Entry.class){if(flight==this)done(gen,obj,sent?null:"手机服务未连接，未提交");}}
  public void onServiceDisconnected(ComponentName name){fail();}
  public void onBindingDied(ComponentName name){fail();}
  public void onNullBinding(ComponentName name){fail();}
  public void onServiceConnected(ComponentName name,IBinder binder){
   synchronized(Entry.class){
    if(flight!=this||sent)return;
    try{
     Class<?> type=bridge.getClass().getDeclaredField("mQueryRequest").getType();
     for(Class<?> stub:type.getDeclaredClasses())for(java.lang.reflect.Method m:stub.getDeclaredMethods()){
      if(java.lang.reflect.Modifier.isStatic(m.getModifiers())&&m.getReturnType()==type&&m.getParameterCount()==1&&m.getParameterTypes()[0]==IBinder.class){
       m.setAccessible(true);send(m.invoke(null,binder),pending);return;
      }
     }
    }catch(Throwable e){log("link-error "+e.getClass().getSimpleName());}
    fail();
   }
  }
  void send(Object remote,String text){
   if(remote==null||SystemClock.elapsedRealtime()-start>=13000){fail();return;}
   pending=null;
  Bundle b=new Bundle();b.putString("action",PlayPolicy.route(ACTION,text));b.putString("query",text);
  ResultReceiver local=new ResultReceiver(main){
   protected void onReceiveResult(int code,Bundle data){
    if(code==3){if(data!=null)progress(Flight.this,data.getString("part"));return;}
    if(code==2){
     if(gen==generation)log(data!=null&&text.equals(data.getString("input"))?"route-verbatim":"route-input-mismatch");
     return;
    }
    if(data!=null&&data.containsKey("stages"))log("route-events "+data.getInt("stages"));
    done(gen,obj,code==0&&data!=null?data.getString("answer"):null);}
  };
  Parcel parcel=Parcel.obtain();
  try{
   local.writeToParcel(parcel,0);parcel.setDataPosition(0);
   b.putParcelable("reply",ResultReceiver.CREATOR.createFromParcel(parcel));
  }finally{parcel.recycle();}
   b.putLong("deadline",start+13000);
   sent=true;
   callMethod(remote,"l",b);
  }
 }
 static void inspectFaces(ClassLoader cl){
  try{
   if(!new java.io.File(context.getFilesDir(),"bandai-162-probe").createNewFile())return;
   String root="com.xiaomi.fitness.device.contact.export.";
   Class<?> contact=findClass(root+"DeviceContact",cl);
   Object instance=null;
   for(java.lang.reflect.Field f:contact.getDeclaredFields()){
    if(java.lang.reflect.Modifier.isStatic(f.getModifiers())&&f.getType().getName().endsWith("$Companion")){
     f.setAccessible(true);instance=callStaticMethod(findClass(root+"DeviceSyncExtKt",cl),"getInstance",f.get(null));break;
    }
   }
   if(instance==null){log("face-contact-error");return;}
   Class<?> cb=findClass(root+"OnSyncCallback",cl);
   Object listener=java.lang.reflect.Proxy.newProxyInstance(cl,new Class[]{cb},(proxy,method,args)->{
    String n=method.getName();
    if(n.equals("hashCode"))return System.identityHashCode(proxy);
    if(n.equals("equals"))return proxy==args[0];
    if(n.equals("toString"))return "FaceQuery";
    try{
     if(n.equals("onError"))log("face-read-error "+args[2]);
     if(n.equals("onSuccess")){
      Object group=callMethod(callMethod(callMethod(args[2],"getPacket"),"G"),"z");
      Object[] faces=(Object[])getObjectField(group,"c");
      log("route-faces count="+faces.length);
      for(Object face:faces){
       Object[] slots=(Object[])getObjectField(face,"r");
       String label=String.valueOf(getObjectField(face,"d")).replaceAll("[\\r\\n]"," ");
       log("route-face");
      }
     }
    }catch(Throwable e){log("face-result-error "+e.getClass().getSimpleName());}
    return null;
   });
   Object p=newInstance(findClass("oyt",cl));setIntField(p,"e",4);setIntField(p,"f",0);
   callMethod(instance,"call",p,true,listener,0);
  }catch(Throwable e){log("face-init-error "+e.getClass().getSimpleName());}
 }
 static void healthInit(ClassLoader cl){
  try{
   XposedBridge.hookAllMethods(findClass(ROOT+"base.BaseAivsSpeechRecognizerManager",cl),"dialogFinish",new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam p){
     if(getObjectField(p.thisObject,"mEventSession")!=null)log("route-manager-finish");
    }
   });
  }catch(Throwable e){log("manager-observer-error");}
  try{
   XposedBridge.hookAllMethods(findClass(ROOT+"bluetooth.BluetoothSpeechRecognizerManager",cl),"receiveAudioCommand",new XC_MethodHook(){
    protected void beforeHookedMethod(MethodHookParam p){
     int type=((Number)callMethod(p.args[1],"getType")).intValue();
     if(type==1){
      lastDraw=0;
      byte[] flags=(byte[])callMethod(p.args[1],"getData");
      log("route-open fields="+(flags==null?0:flags.length)+" tts="+(flags!=null&&flags.length==2&&flags[1]==1));
     }
     if(type!=2&&type!=3&&type!=4)log("route-band-event "+type);
     if(type==3)log("route-input-stop");
     if(type==4){
      
      synchronized(Entry.class){
       generation++;clearFlight();cancelReading();session="";submitted=true;
      }
      log("route-session-close afterDrawMs="+(lastDraw==0?-1:SystemClock.elapsedRealtime()-lastDraw));
     }
    }
   });
  }catch(Throwable e){log("input-observer-error");}
  bridge=getStaticObjectField(findClass(ROOT+"util.BindVoiceAssistUtil",cl),"INSTANCE");
  findAndHookMethod(ROOT+"bluetooth.BluetoothInstructionCapabilityImpl",cl,"process","com.xiaomi.ai.api.common.Instruction",new XC_MethodHook(){
   protected void beforeHookedMethod(MethodHookParam p){try{handle(p);}catch(Throwable e){log("handle-error "+e.getClass().getSimpleName());}}
  });
  findAndHookMethod(ROOT+"base.BaseAivsService",cl,"postEvent","com.xiaomi.ai.api.common.Event",new XC_MethodHook(){
   protected void beforeHookedMethod(MethodHookParam p){
    boolean recognized=Boolean.TRUE.equals(marked.get());
    marked.remove();
    if(!recognized){
     try{
      if(!"SpeechRecognizer.Recognize".equals(callMethod(p.args[0],"getFullName")))return;
      for(StackTraceElement e:Thread.currentThread().getStackTrace())if(e.getMethodName().equals("startAsrTtsNlp"))recognized=true;
     }catch(Throwable ignored){}
     if(!recognized)return;
    }
    begin((String)callMethod(p.args[0],"getId"));
   }
  });
  findAndHookMethod("com.xiaomi.ai.api.Execution$RequestControl",cl,"setDisabled",List.class,new XC_MethodHook(){
   protected void beforeHookedMethod(MethodHookParam p){
    boolean asr=false;
    for(StackTraceElement e:Thread.currentThread().getStackTrace())if(e.getMethodName().equals("startAsrTtsNlp"))asr=true;
    if(!asr)return;
    marked.remove();
    List<Object> values=new java.util.LinkedList<>((List<?>)p.args[0]);
    Object nlp=getStaticObjectField(findClass("com.xiaomi.ai.api.Execution$RequestControlType",cl),"NLP");
    values.add(nlp);p.args[0]=values;marked.set(true);
   }
  });
  
  main.postDelayed(()->inspectFaces(cl),8500);log("health-ready");
 }
 public void handleLoadPackage(XC_LoadPackage.LoadPackageParam l){
  phone="com.miui.voiceassist".equals(l.processName)&&"com.miui.voiceassist".equals(l.packageName);
  if(!phone&&!("com.mi.health".equals(l.packageName)&&"com.mi.health:device".equals(l.processName)))return;
  main=new Handler(Looper.getMainLooper());
  findAndHookMethod(Application.class,"attach",Context.class,new XC_MethodHook(){
   protected void afterHookedMethod(MethodHookParam p){
    try{
     context=(Context)p.args[0];
     if(!"8.2.65.4714".equals(context.getPackageManager().getPackageInfo("com.miui.voiceassist",0).versionName))return;
     if(!phone&&!"3.59.2".equals(context.getPackageManager().getPackageInfo("com.mi.health",0).versionName))return;
     if(phone)phoneInit(context.getClassLoader());else healthInit(context.getClassLoader());
    }catch(Throwable e){log("init-error "+e.getClass().getSimpleName());}
   }
  });
 }
}























