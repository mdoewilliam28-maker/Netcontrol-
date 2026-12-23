package com.netcontrol.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.URL
import java.util.Locale

private val bg = Color(0xFF090D16)
private val panel = Color(0xFF151D2B)
private val gold = Color(0xFFE3B64B)
private val muted = Color(0xFF9AA7B8)

class MainActivity : ComponentActivity() {
 private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); perms.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.NEARBY_WIFI_DEVICES)); setContent { App() } }
}
data class Net(val connected:Boolean,val ssid:String,val ip:String,val gateway:String,val signal:String)
data class Device(val ip:String)

@Composable fun App() {
 val ctx= LocalContext.current; val scope= rememberCoroutineScope()
 var tab by remember { mutableStateOf("Home") }; var net by remember { mutableStateOf(readNet(ctx)) }
 var devices by remember { mutableStateOf(emptyList<Device>()) }; var busy by remember { mutableStateOf(false) }
 var ping by remember { mutableStateOf("Not tested") }; var speed by remember { mutableStateOf("Not tested") }
 Scaffold(containerColor=bg,bottomBar={ NavigationBar(containerColor=panel) { listOf("Home","Devices","Router","Access","Security","Insights").forEach { t -> NavigationBarItem(selected=tab==t,onClick={tab=t},icon={ Icon(when(t){"Home"->Icons.Default.Home;"Devices"->Icons.Default.Devices;"Router"->Icons.Default.Router;"Access"->Icons.Default.People;"Security"->Icons.Default.Security;else->Icons.Default.Insights},null) },label={Text(t)}) } } }) { pad ->
 Column(Modifier.fillMaxSize().background(bg).padding(pad).padding(14.dp)) {
  Row(verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("NETCONTROL",color=gold,fontWeight=FontWeight.Bold); Text("Network management",color=Color.White,style=MaterialTheme.typography.titleLarge) }; IconButton(onClick={net=readNet(ctx)}) { Icon(Icons.Default.Refresh,null,tint=gold) } }
  Spacer(Modifier.height(12.dp))
  when(tab) {
   "Home" -> LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
    item { CardPanel { Text("CONNECTION",color=muted); Text(if(net.connected)"Connected" else "No internet detected",color=Color.White,style=MaterialTheme.typography.headlineSmall); Text(net.ssid,color=muted) } }
    item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ Metric("Local IP",net.ip,Modifier.weight(1f)); Metric("Gateway",net.gateway,Modifier.weight(1f)) } }
    item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ Metric("Signal",net.signal,Modifier.weight(1f)); Metric("Latency",ping,Modifier.weight(1f)) } }
    item { Metric("Download speed",speed,Modifier.fillMaxWidth()) }
    item { ActionButton("Diagnose connection",busy){ scope.launch{busy=true;ping=diagnose();busy=false} } }
    item { ActionButton("Run download speed test",busy){scope.launch{busy=true;speed=speedTest();busy=false}} }
   }
   "Devices" -> Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
    Text("LOCAL DEVICE DISCOVERY",color=gold,fontWeight=FontWeight.Bold); Text("Best-effort scan. Some devices do not respond to local probes.",color=muted)
    ActionButton("Scan local network",busy){scope.launch{busy=true;devices=scan(ctx);busy=false}}
    LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(devices){d->CardPanel{Text(d.ip,color=Color.White);Text("Responded to discovery",color=muted)}}}
   }
   "Router" -> Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
    Text("ROUTER ADMINISTRATION",color=gold,fontWeight=FontWeight.Bold)
    CardPanel{Text("Gateway",color=muted);Text(net.gateway,color=Color.White,style=MaterialTheme.typography.titleLarge)}
    ActionButton("Open router login page",false){openRouter(ctx,net.gateway)}
    OutlinedButton(onClick={ctx.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))},modifier=Modifier.fillMaxWidth()){Text("Android Wi-Fi settings")}
    Text("Blocking devices, guest Wi-Fi, QoS and reboot need tested support for the exact router model and firmware.",color=muted)
   }
   "Access" -> Access(ctx,net,devices)
   "Security" -> Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
    Text("SECURITY CHECKLIST",color=gold,fontWeight=FontWeight.Bold)
    listOf("Use WPA2-AES or WPA3","Change default administrator password","Keep router firmware updated","Disable WPS if not needed","Review unknown devices in router client list","Use a guest network for visitors").forEach{CardPanel{Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Shield,null,tint=gold);Spacer(Modifier.width(8.dp));Text(it,color=Color.White)}}}
   }
   else -> Column(verticalArrangement=Arrangement.spacedBy(10.dp)){Text("NETWORK INSIGHTS",color=gold,fontWeight=FontWeight.Bold);Metric("Latest latency",ping,Modifier.fillMaxWidth());Metric("Latest download speed",speed,Modifier.fillMaxWidth());Text("Reliable per-device data usage requires router statistics; Android does not expose all clients' traffic.",color=muted)}
  }
 }
} }
}

@Composable fun Access(ctx:Context,net:Net,devices:List<Device>){
 val prefs= remember{securePrefs(ctx)}; var user by remember{mutableStateOf(prefs.getString("u","")?:"")}; var pass by remember{mutableStateOf(prefs.getString("p","")?:"")}; var msg by remember{mutableStateOf("Credentials remain encrypted on this phone; NetControl does not send them automatically.")}
 Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
  Text("USER ACCESS MANAGER",color=gold,fontWeight=FontWeight.Bold)
  Text("Only use a router account you are authorised to manage. The sticker may show Wi-Fi credentials, not administrator credentials.",color=muted)
  CardPanel{
   OutlinedTextField(user,{user=it},label={Text("Admin username")},modifier=Modifier.fillMaxWidth(),singleLine=true)
   OutlinedTextField(pass,{pass=it},label={Text("Admin password")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth(),singleLine=true)
   ActionButton("Save encrypted credentials",false){try{prefs.edit().putString("u",user).putString("p",pass).apply();msg="Saved securely on this device."}catch(e:Exception){msg="Secure storage error: ${e.message}"}}
   TextButton(onClick={prefs.edit().clear().apply();user="";pass="";msg="Saved data cleared."}){Text("Clear saved data")}
   Text(msg,color=muted)
  }
  ActionButton("Open router administration",false){openRouter(ctx,net.gateway)}
  Text("Device labels are local notes only. To actually block or unblock a device, use your router's own Access Control page.",color=muted)
  devices.forEach{CardPanel{Text(it.ip,color=Color.White)}}
 }
}
private fun securePrefs(ctx:Context):android.content.SharedPreferences{val key=MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();return EncryptedSharedPreferences.create(ctx,"netcontrol",key,EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)}
@Composable fun CardPanel(content:@Composable ColumnScope.()->Unit){Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp),content=content)}}
@Composable fun Metric(label:String,value:String,modifier:Modifier=Modifier){CardPanel{Text(label,color=muted);Text(value,color=Color.White,fontWeight=FontWeight.Bold)}}
@Composable fun ActionButton(label:String,busy:Boolean,onClick:()->Unit){Button(onClick=onClick,enabled=!busy,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=gold,contentColor=bg)){if(busy)CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp)else Text(label,fontWeight=FontWeight.Bold)}}
fun readNet(ctx:Context):Net{val cm=ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager;val connected=cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)==true;val wm=ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager;@Suppress("DEPRECATION") val info=wm.connectionInfo;@Suppress("DEPRECATION") val ssid=info.ssid?.removePrefix("\"")?.removeSuffix("\"")?.takeIf{it!="<unknown ssid>"}?:"SSID unavailable";@Suppress("DEPRECATION") val ip=ip(info.ipAddress).ifBlank{"Unavailable"};@Suppress("DEPRECATION") val gateway=ip(wm.dhcpInfo.gateway).ifBlank{"Unavailable"};@Suppress("DEPRECATION") val rssi=info.rssi;return Net(connected,ssid,ip,gateway,if(rssi in -100..0)"$rssi dBm" else "Unavailable")}
fun ip(v:Int)=if(v==0)"" else (0..3).joinToString("."){((v shr(it*8)) and 255).toString()}
suspend fun diagnose()=withContext(Dispatchers.IO){val start=System.currentTimeMillis();val ok=try{InetAddress.getByName("1.1.1.1").isReachable(2500)}catch(_:Exception){false};if(ok)"~${System.currentTimeMillis()-start} ms" else "No ping response"}
suspend fun speedTest()=withContext(Dispatchers.IO){try{val c=URL("https://speed.cloudflare.com/__down?bytes=1000000").openConnection().apply{connectTimeout=7000;readTimeout=10000};val start=System.nanoTime();var bytes=0L;c.getInputStream().use{input->val b=ByteArray(8192);while(true){val n=input.read(b);if(n<0)break;bytes+=n}};"%.2f Mbps approx.".format(Locale.US,bytes*8.0/((System.nanoTime()-start)/1e9)/1e6)}catch(_:Exception){"Test unavailable"}}
suspend fun scan(ctx:Context):List<Device> = withContext(Dispatchers.IO){val parts=readNet(ctx).ip.split(".");if(parts.size!=4)return@withContext emptyList();val prefix=parts.take(3).joinToString(".");val result=mutableListOf<Device>();for(i in 1..254){val host="$prefix.$i";try{if(InetAddress.getByName(host).isReachable(80))result.add(Device(host))}catch(_:Exception){}};result.take(60)}
fun openRouter(ctx:Context,gateway:String){val host=gateway.takeIf{it!="Unavailable"}?:"192.168.1.1";ctx.startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("http://$host")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
