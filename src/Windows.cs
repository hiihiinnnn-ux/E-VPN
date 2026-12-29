using System;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Diagnostics;
using System.Net.NetworkInformation;
using System.Text.RegularExpressions;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Media.Imaging;
using System.Windows.Threading;
using System.Windows.Markup;
using System.Threading.Tasks;
using System.Windows.Automation;
[assembly: AssemblyTitle("E-VPN")]
[assembly: AssemblyCompany("EL Ecosystem")]
[assembly: AssemblyVersion("0.1.2.0")]
class EVPN {
 readonly string home=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles),"Cloudflare","Cloudflare WARP");
 string cli { get {return Path.Combine(home,"warp-cli.exe");} }
 Window w;
 T Get<T>(string id) where T:class {return (T)w.FindName(id);}
 Button B(string id){return Get<Button>(id);}
 bool busy,active,on;
 string last="", note="";
 DateTime expires;
 DispatcherTimer timer=new DispatcherTimer{Interval=TimeSpan.FromSeconds(3)};
 public EVPN(){
  Assembly asm=Assembly.GetExecutingAssembly();
  using(var s=asm.GetManifestResourceStream("Window.xaml")) w=(Window)XamlReader.Load(s);
  var im=new BitmapImage();im.BeginInit();im.CacheOption=BitmapCacheOption.OnLoad;
  using(var s=asm.GetManifestResourceStream("relay.png")) {im.StreamSource=s;im.EndInit();}
  Get<Image>("Logo").Source=w.Icon=im;
  Get<Grid>("Bar").MouseLeftButtonDown+=(s,e)=>{if(e.LeftButton==System.Windows.Input.MouseButtonState.Pressed)w.DragMove();};
  B("Min").Click+=(s,e)=>w.WindowState=WindowState.Minimized;
  B("Quit").Click+=(s,e)=>w.Close();
  B("Done").Click+=(s,e)=>Get<Border>("Sheet").Visibility=Visibility.Collapsed;
  B("Provider").Click+=(s,e)=>Open();
  B("Switch").Click+=(s,e)=>Run(true);
  B("Details").Click+=(s,e)=>{Details();Get<Border>("Sheet").Visibility=Visibility.Visible;};
  timer.Tick+=(s,e)=>{if(w.WindowState!=WindowState.Minimized)Run(false);};
  w.Loaded+=(s,e)=>{Run(false);timer.Start();};w.Closed+=(s,e)=>timer.Stop();
  Canvas waves=Get<Canvas>("Waves");
  for(int i=0;i<27;i++){
   double a=i/26.0;
   var p=new System.Windows.Shapes.Polyline{Stroke=Brushes.White,StrokeThickness=.8,Opacity=.085+.15*Math.Sin(a*Math.PI)};
   for(int x=-200;x<=200;x+=2)p.Points.Add(new Point(x+194,86+Math.Sin(x*.021+a*2)*23+Math.Sin(x*.035-a*1.6)*12+(a-.5)*66));
   waves.Children.Add(p);
  }
 }
 void Open(){
  string app=Path.Combine(home,"Cloudflare WARP.exe");
  try {Process.Start(new ProcessStartInfo(File.Exists(app)?app:"https://developers.cloudflare.com/warp-client/get-started/windows/"){UseShellExecute=true});}
  catch{MessageBox.Show(w,"Open Cloudflare WARP from the Windows Start menu.","E-VPN");}
 }
 string Call(string arg){
  var si=new ProcessStartInfo(cli,"--no-ansi "+arg){UseShellExecute=false,CreateNoWindow=true,RedirectStandardOutput=true,RedirectStandardError=true,RedirectStandardInput=true,WorkingDirectory=home};
  using(var p=Process.Start(si)){
   p.StandardInput.Close();
   var stdout=p.StandardOutput.ReadToEndAsync();var stderr=p.StandardError.ReadToEndAsync();
   if(!p.WaitForExit(5500)){try{p.Kill();}catch{}throw new Exception("timeout");}
   if(p.ExitCode!=0)throw new Exception("WARP is unavailable");
   string result=stdout.Result.Trim();
   if(result.IndexOf("terms of service",StringComparison.OrdinalIgnoreCase)>=0)throw new Exception("setup");
   return result;
  }
 }
 static string Parse(string s){
  var m=Regex.Match(s,@"(?im)^\s*(?:status(?: update)?\s*:\s*)?(disconnected|disconnecting|connecting|connected|paused|disabled)\b");
  return m.Success?m.Groups[1].Value.ToLowerInvariant():"unknown";
 }
 static NetworkInterface Adapter(){
  return NetworkInterface.GetAllNetworkInterfaces().FirstOrDefault(a=>a.OperationalStatus==OperationalStatus.Up &&
   (a.Name.IndexOf("CloudflareWARP",StringComparison.OrdinalIgnoreCase)>=0 || a.Description.IndexOf("Cloudflare WARP",StringComparison.OrdinalIgnoreCase)>=0 || a.Name.IndexOf("Cloudflare WARP",StringComparison.OrdinalIgnoreCase)>=0));
 }
 void Details(){
  string t="Provider\nCloudflare WARP\n\nService\n"+last;
  try{var a=Adapter();if(a!=null){
   var props=a.GetIPProperties();var s=a.GetIPStatistics();
   t+="\n\nInterface\n"+a.Name+"\n\nAddresses\n"+string.Join("\n",props.UnicastAddresses.Select(n=>n.Address.ToString()))+
   "\n\nDNS\n"+string.Join("\n",props.DnsAddresses.Select(n=>n.ToString()))+
   "\n\nAdapter totals\n"+String.Format("Received  {0:N1} MB\nSent      {1:N1} MB",s.BytesReceived/1048576d,s.BytesSent/1048576d);
  }else t+="\n\nNo active WARP adapter.";}catch{t+="\n\nAdapter details unavailable.";}
  t+="\n\nClosing E-VPN leaves the WARP service in its current state.";
  Get<TextBlock>("Report").Text=t;
 }
 void Display(string title,string info,bool value){
  Get<TextBlock>("Status").Text=title;Get<TextBlock>("Info").Text=info;
  AutomationProperties.SetName(B("Switch"),active?"Disconnect WARP":"Connect WARP");
  if(on==value)return;on=value;
  var fade=new DoubleAnimation(value?1:0,TimeSpan.FromMilliseconds(290));Get<Border>("Active").BeginAnimation(UIElement.OpacityProperty,fade);
  var move=new DoubleAnimation(value?80:0,TimeSpan.FromMilliseconds(310)){EasingFunction=new CubicEase{EasingMode=EasingMode.EaseInOut}};
  Get<Grid>("Knob").RenderTransform.BeginAnimation(TranslateTransform.XProperty,move);
 }
 async void Run(bool tap){
  if(busy)return;
  if(!File.Exists(cli)){
   last="Missing";Display("Set up WARP","Install Cloudflare WARP for Windows.",false);
   B("Provider").Content="Get Cloudflare WARP";if(tap)Open();return;
  }
  busy=true;
  try{
   if(tap){
    if(last=="unknown"||last=="Unavailable"){Open();return;}
    B("Switch").IsEnabled=false;
    bool stop=active;Display(stop?"Disconnecting":"Connecting","Cloudflare WARP",on);
    await Task.Run(()=>{if(!stop)Call("mode warp+doh");Call(stop?"disconnect":"connect");});
    await Task.Delay(350);
   }
   string state=await Task.Run(()=>Parse(Call("status")));
   bool adapter=await Task.Run(()=>Adapter()!=null);
   last=state;active=state=="connected"||state=="connecting";
   bool confirmed=state=="connected"&&adapter;
   string title=confirmed?"Connected":state=="connected"?"Check mode":state=="unknown"?"Check WARP":Char.ToUpper(state[0])+state.Substring(1);
   string info=state=="connected"&&!adapter?"WARP adapter not detected. Check VPN mode.":state=="unknown"?"Open WARP to verify service status.":"Cloudflare WARP";
   Display(title,DateTime.UtcNow<expires?note:info,confirmed);
   if(Get<Border>("Sheet").IsVisible)Details();
  }catch{
   if(tap){note="Request failed. Open WARP to check settings.";expires=DateTime.UtcNow.AddSeconds(8);}
   last="Unavailable";Display("Check WARP","Open Cloudflare WARP and complete setup.",false);
  }finally{busy=false;B("Switch").IsEnabled=true;}
 }
 [STAThread] static int Main(string[] args){
  var a=new Application();var app=new EVPN();
#if TEST
  string[] expected={"connected","disconnected","connecting","unknown","unknown"};
  int i=0;foreach(string s in new[]{"Status update: Connected","Status update: Disconnected\nReason: Manual","Connecting","Unable to connect","Not connected"})if(Parse(s)!=expected[i++])return 5;
  app.Display("Disconnected","Cloudflare WARP",false);
  var root=(FrameworkElement)app.w.Content;root.Measure(new Size(390,596));root.Arrange(new Rect(0,0,390,596));root.UpdateLayout();
  var bmp=new RenderTargetBitmap(390,596,96,96,PixelFormats.Pbgra32);bmp.Render(root);
  var encoder=new PngBitmapEncoder();encoder.Frames.Add(BitmapFrame.Create(bmp));using(var f=File.Create("build/test-window.png"))encoder.Save(f);
  Console.WriteLine("WPF window and status checks passed");return 0;
#else
  return a.Run(app.w);
#endif
 }
}
