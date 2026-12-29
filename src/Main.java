package space.eos.evpn;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.animation.ValueAnimator;
import android.net.*;
import android.content.*;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.*;
import com.wireguard.config.Config;
import com.wireguard.android.backend.*;
import static com.wireguard.android.backend.Tunnel.State.*;

public final class Main extends Activity {
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 static GoBackend engine;
 static final Tunnel tunnel=new Tunnel(){
  public String getName(){return "E-VPN";}
  public void onStateChange(State s){}
 };
 static volatile boolean busy;
 static volatile long since, rx, tx, handshake;
 static volatile String issue="";
 final Handler ui=new Handler(Looper.getMainLooper());
 boolean visible,reading,up;
 TextView status,hint,profile,tools;
 SwitchArt art;
 float density;
 int px(float x){return Math.round(x*density);}
 TextView label(String title,int size,int color){
  TextView l=new TextView(this);l.setText(title);l.setTextColor(color);l.setTextSize(size);
  l.setGravity(Gravity.CENTER);l.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));return l;
 }
 GradientDrawable pill(int color,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(px(radius));return d;
 }
 void add(LinearLayout layer,View v,int height,float weight){
  layer.addView(v,new LinearLayout.LayoutParams(-1,height<0?height:px(height),weight));
 }
 void spacer(LinearLayout layer,float weight){add(layer,new View(this),0,weight);}
 TextView action(String title){
  TextView a=label(title,15,0xffededed);a.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22ffffff),pill(0xff303030,22),null));
  a.setClickable(true);a.setFocusable(true);return a;
 }
 public void onCreate(Bundle b){
  super.onCreate(b);density=getResources().getDisplayMetrics().density;
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
  box.setGravity(Gravity.CENTER_HORIZONTAL);box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  box.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff424242,0xff222222,0xff121212}));
  box.setOnApplyWindowInsetsListener((v,w)->{
    Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
    v.setPadding(i.left+px(22),i.top+px(15),i.right+px(22),i.bottom+px(16));return w;
  });
  LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);col.setGravity(Gravity.CENTER_HORIZONTAL);
  box.addView(col,new LinearLayout.LayoutParams(Math.min(px(430),Math.max(px(190),getResources().getDisplayMetrics().widthPixels-px(44))),-1));
  TextView logo=label("E-VPN",21,Color.WHITE);logo.setGravity(Gravity.CENTER_VERTICAL);logo.setTypeface(Typeface.DEFAULT_BOLD);logo.setLetterSpacing(-.035f);
  logo.setCompoundDrawablesWithIntrinsicBounds(null,null,null,null);
  Drawable icon=getApplicationInfo().loadIcon(getPackageManager());icon.setBounds(0,0,px(36),px(36));logo.setCompoundDrawables(icon,null,null,null);logo.setCompoundDrawablePadding(px(10));
  add(col,logo,48,0);spacer(col,1);
  status=label("Checking",32,Color.WHITE);status.setLetterSpacing(-.035f);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);add(col,status,-2,0);
  hint=label("WireGuard",13,0xffc1c1c1);hint.setPadding(0,px(7),0,0);add(col,hint,-2,0);
  art=new SwitchArt(this);art.setOnClickListener(v->toggle());art.setFocusable(true);
  add(col,art,163,0);spacer(col,1);
  profile=action("Import WireGuard profile");profile.setOnClickListener(v->options());add(col,profile,57,0);
  add(col,new View(this),10,0);
  tools=action("Network details");tools.setOnClickListener(v->details());add(col,tools,54,0);
  TextView footer=label("E-VPN    /    0.1.2",12,0xffb8b8b8);add(col,footer,42,0);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(box);setContentView(scroll);
 }
 boolean has(){return Profiles.path(this).toFile().isFile();}
 void options(){
  String[] opts=has()?new String[]{"Import another .conf","Get Proton VPN Free","Remove saved profile"}:new String[]{"Import .conf","Get Proton VPN Free"};
  new AlertDialog.Builder(this).setTitle("WireGuard").setItems(opts,(d,i)->{
   if(i==1){new AlertDialog.Builder(this).setTitle("Proton VPN Free").setMessage("Sign in to Proton VPN. Open Downloads → WireGuard configuration. Choose Android and a free server, create the file, then import it here. Keep it private.").setPositiveButton("Open Proton",(a,z)->{
    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://account.protonvpn.com/downloads")));}catch(Exception e){toast("Open account.protonvpn.com in your browser.");}
   }).setNegativeButton("Close",null).show();return;}
   if(busy||up){toast("Disconnect first.");return;}
   if(i==0){try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),8);}catch(Exception e){toast("File picker unavailable.");}}
   else new AlertDialog.Builder(this).setMessage("Remove the local profile? The original file will remain in Downloads.").setNegativeButton("Cancel",null).setPositiveButton("Remove",(a,z)->job(()->Profiles.forget(this),"Could not remove profile")).show();
  }).show();
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void toggle(){
  if(busy)return;
  if(up){switchTo(false);return;}if(!has()){options();return;}
  Intent ask=VpnService.prepare(this);
  if(ask!=null)startActivityForResult(ask,9);else switchTo(true);
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(result!=RESULT_OK){if(code==9)toast("VPN permission is required.");return;}
  if(code==9)switchTo(true);
  if(code==8&&data!=null&&data.getData()!=null&&!up&&!busy){
   Uri uri=data.getData();if(!"content".equals(uri.getScheme()))return;
   job(()->{try(InputStream in=getContentResolver().openInputStream(uri)){Profiles.save(this,in);}},"Invalid profile or storage error");
  }
 }
 interface Job{void run()throws Exception;}
 void job(Job work,String message){
  if(busy)return;busy=true;issue="";render();
  worker.execute(()->{try{work.run();}catch(Exception|LinkageError e){issue=message;}finally{busy=false;ui.post(this::check);}});
 }
 GoBackend backend(){if(engine==null)engine=new GoBackend(getApplicationContext());return engine;}
 void switchTo(boolean start){
  job(()->{
   Config cfg=start?Profiles.load(this):null;
   if(backend().setState(tunnel,start?UP:DOWN,cfg)!=(start?UP:DOWN))throw new IOException();
   since=SystemClock.elapsedRealtime();handshake=rx=tx=0;
  },start?"Check profile, permission and network":"Disconnect failed. Check system VPN.");
 }
 void check(){
  if(!visible||reading||busy)return;reading=true;
  worker.execute(()->{
   boolean current=false;
   try{
    current=backend().getState(tunnel)==UP;
    if(current){
     Statistics stats=engine.getStatistics(tunnel);rx=stats.totalRx();tx=stats.totalTx();long last=0;
     for(var k:stats.peers())last=Math.max(last,stats.peer(k).latestHandshakeEpochMillis());
     handshake=last;
    }
   }catch(Exception|LinkageError e){issue="Tunnel status unavailable";}
   final boolean result=current;
   ui.post(()->{reading=false;up=result;if(visible){render();ui.removeCallbacks(poll);ui.postDelayed(poll,1250);}});
  });
 }
 final Runnable poll=this::check;
 public void onResume(){super.onResume();visible=true;check();}
 public void onPause(){visible=false;ui.removeCallbacks(poll);super.onPause();}
 static String units(long n){return n<1024?n+" B":n<1048576?String.format(Locale.US,"%.1f KB",n/1024d):String.format(Locale.US,"%.1f MB",n/1048576d);}
 long age(){return Math.max(0,(System.currentTimeMillis()-handshake)/1000);}
 void render(){
  boolean ready=has();boolean recent=up&&handshake>0&&age()<180;
  String title=busy?"Working…":recent?"Connected":up?(handshake==0?"Handshaking":"Tunnel idle"):"Disconnected";
  if(!title.contentEquals(status.getText()))status.setText(title);
  String sub=up?(recent?"↓ "+units(rx)+"     ↑ "+units(tx):handshake==0?"Waiting for the peer":"Last handshake "+age()+" s ago"):ready?"WireGuard":"No profile";
  hint.setText(issue.isEmpty()?sub:issue);profile.setText(ready?"WireGuard profile":"Add VPN profile");
  art.show(up);art.setContentDescription(up?"Disconnect VPN":ready?"Connect VPN":"Add VPN profile");
  art.setEnabled(!busy);profile.setEnabled(!busy);
 }
 void details(){
  if(!has()){options();return;}
  worker.execute(()->{
   try{
    Config c=Profiles.load(this);StringBuilder info=new StringBuilder("WireGuard\n");
    info.append("\nAddress\n").append(c.getInterface().getAddresses()).append("\n\nDNS\n").append(c.getInterface().getDnsServers());
    for(var p:c.getPeers())info.append("\n\nEndpoint\n").append(p.getEndpoint().map(Object::toString).orElse("Dynamic")).append("\n\nRoutes\n").append(p.getAllowedIps());
    info.append("\n\nLast handshake\n").append(up&&handshake>0?age()+" s ago":"None");
    if(up)info.append("\n\nReceived  "+units(rx)+"\nSent  "+units(tx));
    ui.post(()->{if(visible)new AlertDialog.Builder(this).setTitle("Network details").setMessage(info.toString()).setPositiveButton("Done",null).show();});
   }catch(Exception e){ui.post(()->toast("Import the profile again."));}
  });
 }
 final class SwitchArt extends View {
  float t;boolean target;ValueAnimator animator;
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);Path path=new Path();
  SwitchArt(Context c){super(c);}
  void show(boolean value){if(value==target)return;target=value;if(animator!=null)animator.cancel();
   animator=ValueAnimator.ofFloat(t,value?1:0);animator.setDuration(310);
   animator.addUpdateListener(a->{t=(float)a.getAnimatedValue();invalidate();});animator.start();}
  protected void onDraw(Canvas c){
   float scale=Math.min(density,getWidth()/280f);c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.78f);
   for(int i=0;i<27;i++){float a=i/26f;p.setColor(Color.argb((int)(25+(36+32*t)*Math.sin(a*Math.PI)),235,235,235));path.reset();
    for(int x=-240;x<=240;x+=3){float y=(float)(Math.sin(x*.021+a*2+t)*23+Math.sin(x*.035-a*1.6)*12+(a-.5)*66);
     if(x==-240)path.moveTo(x,y);else path.lineTo(x,y);}
    c.drawPath(path,p);}
   p.setStyle(Paint.Style.FILL);p.setColor(0xff151515);c.drawRoundRect(-86,-46,86,46,46,46,p);
   int a=(int)(48+t*130),b=(int)(92+t*143);
   p.setShader(new LinearGradient(0,-41,0,41,Color.rgb(a,a,a),Color.rgb(b,b,b),Shader.TileMode.CLAMP));
   c.drawRoundRect(-81,-41,81,41,41,41,p);p.setShader(null);
   float x=-40+80*t;p.setColor(0x44000000);c.drawCircle(x,3,36,p);
   p.setShader(new LinearGradient(x,-35,x,35,0xffffffff,0xffbcbcbc,Shader.TileMode.CLAMP));c.drawCircle(x,0,35,p);p.setShader(null);
   p.setColor(0xff343434);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(2.6f);
   c.drawArc(x-11,-10,x+11,12,-52,284,false,p);c.drawLine(x,-12,x,-1,p);
  }
 }
}
