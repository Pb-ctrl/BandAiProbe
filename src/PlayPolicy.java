package local.band.xiaoaitest;
final class PlayPolicy {
 static boolean matchesOutput(boolean media,String expected,String actual){
  return media&&expected!=null&&!expected.isEmpty()&&expected.equals(actual);
 }
 static boolean waitForMedia(boolean sco,boolean normal,int checks){return normal&&sco&&checks<15;}
 static boolean directAllowed(boolean sco,boolean normal){return normal&&!sco;}
 // DefaultPlus 0.5.12 handles query7 before the native assistant can receive playback requests.
 static String route(String base,String text){return matches(text)?base+".resume":base;}
 static boolean accepts(String base,String action,String text){
  return base.equals(action)||(base+".resume").equals(action)&&matches(text);
 }
 static final String STATUS="手机音乐播放状态：";
 static String status(boolean playing){return STATUS+(playing?"已开始播放":"未确认播放，未重试");}
 static boolean matches(String text){
  return text!=null&&text.matches("([\\s，,]*((请)?(帮我)?(用手机|在手机上)?(播放|继续播放|恢复播放|放)(手机(上的|的)?)?(音乐|歌曲)|继续播放|恢复播放)[\\s。！!,，.]*)");
 }
 static boolean eligible(boolean same,boolean idle,boolean paused,boolean canPlay,long before,long now){
  return same&&idle&&paused&&canPlay&&before==now;
 }
}
