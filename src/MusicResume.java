package local.band.xiaoaitest;
import android.media.AudioManager;
import android.media.session.*;
import android.os.SystemClock;
import static local.band.xiaoaitest.Entry.*;

final class MusicResume {
 static MediaController candidate(){
  AudioManager audio=context.getSystemService(AudioManager.class);
  if(audio.getMode()!=AudioManager.MODE_NORMAL||audio.isMusicActive())return null;
  MediaController result=null;
  for(MediaController c:context.getSystemService(MediaSessionManager.class).getActiveSessions(null)){
   PlaybackState s=c.getPlaybackState();
   if(s==null||s.getState()==PlaybackState.STATE_NONE||s.getState()==PlaybackState.STATE_STOPPED)continue;
   if(result!=null||s.getState()!=PlaybackState.STATE_PAUSED||
      (s.getActions()&PlaybackState.ACTION_PLAY)==0||
      c.getPlaybackInfo().getPlaybackType()!=MediaController.PlaybackInfo.PLAYBACK_TYPE_LOCAL||
      c.getPlaybackInfo().getAudioAttributes().getUsage()!=android.media.AudioAttributes.USAGE_MEDIA)return null;
   result=c;
  }
  return result;
 }
 static boolean direct(Request r){
  if(!PlayPolicy.matches(r.text)||waiting!=null)return false;
  log("music-check");
  MediaController c;
  long stamp;
  try{
   c=candidate();
   if(c==null){log("music-skip-session");return false;}
   stamp=c.getPlaybackState().getLastPositionUpdateTime();
  }catch(Throwable e){log("music-error");return false;}
  r.directMusic=true;
  waiting=r;
  resume(r,c,stamp,0,null);
  return true;
 }
 static void resume(Request r,MediaController c,long stamp,int checks,String expected){
  synchronized(r){
   try{
    if(waiting!=r||!r.directMusic||SystemClock.elapsedRealtime()+3300>=r.deadline){
     log("music-skip-request");finishMusic(r,null);return;
    }
    MediaController current=candidate();
    PlaybackState s=current==null?null:current.getPlaybackState();
    if(s==null||!PlayPolicy.eligible(c.getSessionToken().equals(current.getSessionToken()),
       !context.getSystemService(AudioManager.class).isMusicActive(),
       s.getState()==PlaybackState.STATE_PAUSED,(s.getActions()&PlaybackState.ACTION_PLAY)!=0,
       stamp,s.getLastPositionUpdateTime())){
     log("music-skip-changed");finishMusic(r,null);return;
    }
    AudioManager audio=context.getSystemService(AudioManager.class);
    android.media.AudioDeviceInfo comm=android.os.Build.VERSION.SDK_INT>=31?audio.getCommunicationDevice():null;
    boolean sco=comm!=null&&comm.getType()==android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO;
    boolean normal=audio.getMode()==AudioManager.MODE_NORMAL;
    if(PlayPolicy.waitForMedia(sco,normal,checks)){
     if(checks==0)log("music-route-wait");
     String address=checks==0?comm.getAddress():expected;
     if(main.postDelayed(()->resume(r,c,stamp,checks+1,address),r,200))return;
     log("music-error");finishMusic(r,null);return;
    }
    if(!PlayPolicy.directAllowed(sco,normal)||checks>0&&!sameOutput(audio,expected)){
     log("music-skip-route");finishMusic(r,null);return;
    }
    if(android.os.Build.VERSION.SDK_INT>=33){
     MediaSessionManager manager=context.getSystemService(MediaSessionManager.class);
     if(!current.getSessionToken().equals(manager.getMediaKeyEventSession())){
      log("music-skip-target");finishMusic(r,null);return;
     }
     android.view.KeyEvent down=new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,android.view.KeyEvent.KEYCODE_MEDIA_PLAY);
     try{audio.dispatchMediaKeyEvent(down);}
     finally{audio.dispatchMediaKeyEvent(android.view.KeyEvent.changeAction(down,android.view.KeyEvent.ACTION_UP));}
    }else current.getTransportControls().play();
    log("music-sent");
    try{
     android.os.Bundle b=new android.os.Bundle();
     b.putString("part",PlayPolicy.STATUS);
     r.receiver.send(3,b);
    }catch(RuntimeException e){log("stream-error");}
    main.postDelayed(()->verify(r,current,0),r,400);
   }catch(Throwable e){log("music-error");finishMusic(r,null);}
  }
 }
 static boolean sameOutput(AudioManager audio,String expected){
  if(android.os.Build.VERSION.SDK_INT<33||expected==null||expected.isEmpty())return false;
  java.util.List<android.media.AudioDeviceInfo> devices=audio.getAudioDevicesForAttributes(
    new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).build());
  if(devices.size()!=1)return false;
  android.media.AudioDeviceInfo d=devices.get(0);
  return PlayPolicy.matchesOutput(d.getType()==android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||
   d.getType()==android.media.AudioDeviceInfo.TYPE_BLE_HEADSET,expected,d.getAddress());
 }
 static void verify(Request r,MediaController c,int step){
  synchronized(r){
   if(waiting!=r||!r.directMusic)return;
   boolean playing=false;
   try{
    PlaybackState s=c.getPlaybackState();
    playing=s!=null&&s.getState()==PlaybackState.STATE_PLAYING&&context.getSystemService(AudioManager.class).isMusicActive();
   }catch(Throwable e){log("music-error");}
   if(!playing&&step<2&&SystemClock.elapsedRealtime()+1800<r.deadline){
    main.postDelayed(()->verify(r,c,step+1),r,step==0?850:1750);
    return;
   }
   log(playing?"music-playing":"music-unconfirmed");
   finishMusic(r,PlayPolicy.status(playing));
  }
 }
 static void finishMusic(Request r,String status){

  answer(r,status!=null?status:PlayPolicy.status(false));
 }
}
