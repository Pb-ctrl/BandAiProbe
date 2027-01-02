package local.band.xiaoaitest;
import java.io.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
final class Journal{
 static final List<String> allow=Arrays.asList("music-route-wait","music-skip-route","music-skip-target","music-check","music-skip-session","music-skip-request","music-skip-changed","music-sent","music-playing","music-error","music-unconfirmed","accept-error","asr-start","card-error","display-end-error","display-error","face-contact-error","face-init-error","face-read-error","face-result-error","final-text","finish","handle-error","health-ready","init-error","input-observer-error","late-discarded","link-error","link-release-error","manager-observer-error","nlp-error","no-forward","notification-posted","notification-unavailable","notifications-disabled","observer-error","phone-ready","quiet-error","read-error","reading-error","reset-error","route-band-event","route-events","route-face","route-faces","route-input-stop","route-manager-finish","route-open","route-part","route-quiet","route-reading-end","route-reading","route-session-close","route-session-ended","route-stream-end","route-wait","stream-error","stream-send-error","wait-error","route-verbatim","route-input-mismatch");
 static final ExecutorService worker=new ThreadPoolExecutor(0,1,5,TimeUnit.SECONDS,new ArrayBlockingQueue<Runnable>(96),new ThreadPoolExecutor.DiscardPolicy());
 static final String session=UUID.randomUUID().toString().substring(0,8);
 static String format(String s){
  String key=s.split(" ",2)[0];
  if(!allow.contains(key))return "WARN 未知事件";
  String level=key.contains("error")||key.contains("unavailable")?"ERROR 失败":key.matches("music-skip-.*|music-unconfirmed|no-forward|late-discarded|notifications-disabled|route-input-mismatch")?"WARN 跳过或不匹配":"INFO 事件";
  String detail="";
  if(s.matches("finish (unknown|reply|unsent) ms=[0-9]{1,9} recovery=(true|false)")){
   detail=s.substring(6);if(!s.startsWith("finish reply"))level="WARN 未确认回复";
  }else if(s.matches("[a-z-]+ (ms=[0-9]{1,9} )?chars=[0-9]{1,7}"))detail=s.substring(key.length());
  return level+" "+key+detail;
 }
 static void append(File f,String line,long now){
  try{
   File old=new File(f.getPath()+".old");
   for(File x:new File[]{old,f}){
    if(!x.exists()||x.length()==0)continue;
    long first=0;
    try(BufferedReader reader=new BufferedReader(new FileReader(x))){first=Instant.parse(reader.readLine().split(" ")[0]).toEpochMilli();}catch(Exception ignored){}
    if(now-first>=604800000L)try(RandomAccessFile reset=new RandomAccessFile(x,"rw")){reset.setLength(0);}
   }
   if(f.length()+512>131072&&!f.renameTo(old))return;
   try(FileOutputStream stream=new FileOutputStream(f,true)){stream.write((Instant.ofEpochMilli(now)+" "+line+"\n").getBytes("UTF-8"));}
  }catch(Exception ignored){}
 }
}
