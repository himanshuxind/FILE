package com.gushu.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.gushu.nativeapp.data.SupabaseAuthRepository
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink=Color(0xFF09090C); private val Panel=Color(0xFF121217)
private val Panel2=Color(0xFF1A1A21); private val Muted=Color(0xFF9696A3)
private val Gold=Color(0xFFD7B66D); private val Violet=Color(0xFF9B78E8)
private val Blue=Color(0xFF6F9DEB)

class MainActivity:ComponentActivity(){ override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{GushuxApp()}} }
private enum class Page{Auth,Inbox,Chat,Settings}
private data class ChatPreview(val name:String,val message:String,val time:String,val initial:String,val tint:Color,val unread:Int=0,val verified:Boolean=false)
private val previews=listOf(ChatPreview("Gungun","You: okay, talk later ✨","12:42","G",Violet,2,true),ChatPreview("Alex Chen","Sent a photo","Yesterday","A",Blue,0,true),ChatPreview("Sophia Vane","That sounds good!","Mon","S",Color(0xFFB77D9C)))

@Composable private fun GushuxApp(){
 var page by remember{mutableStateOf(Page.Auth)}; var chosen by remember{mutableStateOf(previews.first())}; var dark by remember{mutableStateOf(true)}
 MaterialTheme(colorScheme=darkColorScheme(background=Ink,surface=Panel,surfaceVariant=Panel2,primary=Gold,onBackground=Color.White,onSurface=Color.White,onSurfaceVariant=Muted)){
  Surface(Modifier.fillMaxSize(),color=Ink){
   when(page){
    Page.Auth->AuthScreen{page=Page.Inbox}
    Page.Inbox->InboxScreen({chosen=it;page=Page.Chat},{page=Page.Settings})
    Page.Chat->ChatScreen(chosen){page=Page.Inbox}
    Page.Settings->SettingsScreen(dark,{dark=!dark}){page=Page.Inbox}
   }
  }
 }
}
@Composable private fun Brand(subtitle:String){
 Column(horizontalAlignment=Alignment.CenterHorizontally){
  Box(Modifier.size(66.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Violet.copy(.25f),Blue.copy(.18f)))).border(1.dp,Color.White.copy(.12f),CircleShape),contentAlignment=Alignment.Center){Icon(Icons.Rounded.Forum,null,tint=Gold,modifier=Modifier.size(30.dp))}
  Text("Gushux",modifier=Modifier.padding(top=13.dp),fontSize=42.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-2).sp)
  Text(subtitle.uppercase(),color=Muted,fontSize=9.sp,letterSpacing=2.sp)
 }
}
@Composable private fun AuthScreen(onAuthenticated:()->Unit){
 var tab by remember{mutableIntStateOf(0)}
 var identity by remember{mutableStateOf("")}
 var password by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf<String?>(null)}
 val context= LocalContext.current
 val scope= rememberCoroutineScope()
 val auth= remember{SupabaseAuthRepository(context)}
 Column(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Violet.copy(.18f),Ink),radius=950f)).padding(horizontal=24.dp),horizontalAlignment=Alignment.CenterHorizontally){
  Spacer(Modifier.height(76.dp)); Brand("Private conversations. Zero clutter."); Spacer(Modifier.height(46.dp))
  Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Panel.copy(.96f)).border(1.dp,Color.White.copy(.09f),RoundedCornerShape(26.dp)).padding(18.dp)){
   Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Panel2).padding(4.dp)){
    listOf("Sign in","Create account").forEachIndexed{i,s->Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if(tab==i)Color(0xFF33333D)else Color.Transparent).clickable{tab=i;error=null}.padding(12.dp),contentAlignment=Alignment.Center){Text(s,fontSize=13.sp,fontWeight=if(tab==i)FontWeight.SemiBold else FontWeight.Normal)}}
   }
   Text(if(tab==0)"Welcome back" else "Create your account",modifier=Modifier.padding(top=22.dp),fontSize=23.sp,fontWeight=FontWeight.SemiBold)
   Text("Sign in with the email linked to your Gushux account.",color=Muted,fontSize=12.sp,modifier=Modifier.padding(top=5.dp,bottom=17.dp))
   AuthInput("EMAIL ADDRESS",identity,{identity=it;error=null},"name@example.com")
   Spacer(Modifier.height(13.dp)); AuthInput("PASSWORD",password,{password=it;error=null},"Password",true)
   if(error!=null) Text(error!!,color=Color(0xFFFF8B8B),fontSize=11.sp,modifier=Modifier.padding(top=12.dp))
   Button(onClick={
    if(!busy){
     busy=true;error=null
     scope.launch {
      try {
       if(tab==0) auth.signIn(identity,password) else auth.signUp(identity,password)
       onAuthenticated()
      } catch(t:Throwable){error=t.message ?: "Could not authenticate. Check your connection and try again."}
      finally{busy=false}
     }
    }
   },enabled=!busy,modifier=Modifier.fillMaxWidth().padding(top=20.dp).height(51.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=Gold,contentColor=Ink)){
    if(busy) CircularProgressIndicator(modifier=Modifier.size(18.dp),strokeWidth=2.dp,color=Ink) else {Text(if(tab==0)"Sign in" else "Create account",fontWeight=FontWeight.Bold);Spacer(Modifier.width(8.dp));Icon(Icons.Rounded.ArrowForward,null)}
   }
   Text(if(tab==0)"Secure sign-in · session stored encrypted on device" else "Email confirmation may be required by your Supabase project.",color=Muted,fontSize=10.sp,modifier=Modifier.padding(top=12.dp))
  }
  Spacer(Modifier.weight(1f));Text("◇  END-TO-CONVERSATION PRIVACY",color=Muted,fontSize=9.sp,letterSpacing=1.4.sp,modifier=Modifier.padding(bottom=25.dp))
 }
}
@Composable private fun AuthInput(label:String,value:String,onChange:(String)->Unit,hint:String,secret:Boolean=false){
 Column{Text(label,color=Muted,fontSize=10.sp,letterSpacing=1.4.sp);OutlinedTextField(value,onChange,modifier=Modifier.fillMaxWidth().padding(top=6.dp),singleLine=true,placeholder={Text(hint,color=Muted,fontSize=12.sp)},visualTransformation=if(secret)PasswordVisualTransformation()else androidx.compose.ui.text.input.VisualTransformation.None,shape=RoundedCornerShape(12.dp),colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Gold.copy(.7f),unfocusedBorderColor=Color.White.copy(.1f),focusedContainerColor=Panel2,unfocusedContainerColor=Panel2,focusedTextColor=Color.White,unfocusedTextColor=Color.White))}
}
@Composable private fun InboxScreen(open:(ChatPreview)->Unit,settings:()->Unit){
 var search by remember{mutableStateOf("")}
 Column(Modifier.fillMaxSize().background(Ink)){
  Row(Modifier.fillMaxWidth().padding(start=21.dp,end=15.dp,top=24.dp,bottom=16.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text("Gushux",fontSize=31.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-1.5).sp);Text("YOUR PRIVATE SPACE",color=Muted,fontSize=9.sp,letterSpacing=2.sp)}
   IconButton(onClick=settings){Icon(Icons.Outlined.Settings,"Settings",tint=Muted)}
   Box(Modifier.size(38.dp).clip(CircleShape).background(Panel2),contentAlignment=Alignment.Center){Text("H",color=Gold,fontWeight=FontWeight.SemiBold)}
  }
  OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth().padding(horizontal=17.dp),singleLine=true,placeholder={Text("Search conversations",color=Muted,fontSize=13.sp)},leadingIcon={Icon(Icons.Outlined.Search,null,tint=Muted)},shape=RoundedCornerShape(14.dp),colors=OutlinedTextFieldDefaults.colors(unfocusedBorderColor=Color.White.copy(.08f),focusedBorderColor=Gold.copy(.5f),unfocusedContainerColor=Panel,focusedContainerColor=Panel))
  Row(Modifier.fillMaxWidth().padding(horizontal=21.dp,vertical=18.dp)){Text("MESSAGES",color=Muted,fontSize=10.sp,letterSpacing=2.sp,modifier=Modifier.weight(1f));Text("3 CHATS",color=Gold,fontSize=9.sp)}
  HorizontalDivider(color=Color.White.copy(.07f))
  LazyColumn{items(previews.filter{it.name.contains(search,true)||it.message.contains(search,true)}){c->
   Row(Modifier.fillMaxWidth().clickable{open(c)}.padding(horizontal=18.dp,vertical=15.dp),verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(51.dp).clip(CircleShape).background(c.tint.copy(.18f)).border(1.dp,c.tint.copy(.3f),CircleShape),contentAlignment=Alignment.Center){Text(c.initial,color=c.tint,fontSize=19.sp,fontWeight=FontWeight.SemiBold)}
    Column(Modifier.weight(1f).padding(start=13.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(c.name,fontSize=14.sp,fontWeight=FontWeight.SemiBold);if(c.verified){Spacer(Modifier.width(5.dp));Icon(Icons.Rounded.Verified,null,tint=Blue,modifier=Modifier.size(14.dp))}};Text(c.message,color=Muted,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=5.dp))}
    Column(horizontalAlignment=Alignment.End){Text(c.time,color=Muted,fontSize=10.sp);if(c.unread>0){Spacer(Modifier.height(6.dp));Box(Modifier.size(19.dp).clip(CircleShape).background(Gold),contentAlignment=Alignment.Center){Text(c.unread.toString(),color=Ink,fontSize=10.sp,fontWeight=FontWeight.Bold)}}}
   };HorizontalDivider(Modifier.padding(start=82.dp),color=Color.White.copy(.045f))
  }}
  Spacer(Modifier.weight(1f));Text("Preview layout · live data not connected",color=Muted.copy(.65f),fontSize=10.sp,modifier=Modifier.align(Alignment.CenterHorizontally).padding(bottom=18.dp))
 }
}
@Composable private fun ChatScreen(chat:ChatPreview,onBack:()->Unit){
 var draft by remember{mutableStateOf("")}
 Column(Modifier.fillMaxSize().background(Ink)){
  Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.AutoMirrored.Rounded.ArrowBack,"Back")};Box(Modifier.size(37.dp).clip(CircleShape).background(chat.tint.copy(.2f)),contentAlignment=Alignment.Center){Text(chat.initial,color=chat.tint)};Column(Modifier.weight(1f).padding(start=10.dp)){Text(chat.name,fontSize=14.sp,fontWeight=FontWeight.SemiBold);Text("Private conversation",fontSize=10.sp,color=Muted)};IconButton(onClick={}){Icon(Icons.Outlined.MoreVert,"More",tint=Muted)}}
  HorizontalDivider(color=Color.White.copy(.07f))
  Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Outlined.Lock,null,tint=Gold,modifier=Modifier.size(26.dp));Text("Your conversation stays private",color=Muted,fontSize=12.sp,modifier=Modifier.padding(top=9.dp));Text("Message history will load after backend integration.",color=Muted,fontSize=10.sp,modifier=Modifier.padding(top=5.dp))}}
  Row(Modifier.fillMaxWidth().padding(11.dp).clip(RoundedCornerShape(21.dp)).background(Panel2).padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick={}){Icon(Icons.Outlined.Add,"Attach",tint=Muted)};TextField(draft,{draft=it},modifier=Modifier.weight(1f),placeholder={Text("Message...",color=Muted,fontSize=13.sp)},maxLines=4,colors=TextFieldDefaults.colors(focusedContainerColor=Color.Transparent,unfocusedContainerColor=Color.Transparent,focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent));IconButton(onClick={draft=""}){Icon(Icons.AutoMirrored.Rounded.Send,"Send",tint=Gold)}}
 }
}
@Composable private fun SettingsScreen(dark:Boolean,toggle:()->Unit,back:()->Unit){
 Column(Modifier.fillMaxSize().background(Ink)){Row(Modifier.fillMaxWidth().height(62.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=back){Icon(Icons.AutoMirrored.Rounded.ArrowBack,"Back")};Text("Settings",fontSize=20.sp,fontWeight=FontWeight.SemiBold)};HorizontalDivider(color=Color.White.copy(.07f));SettingRow("Appearance","Switch app theme",Icons.Outlined.DarkMode,toggle,if(dark)"Dark" else "Light");SettingRow("Privacy & security","PIN, hidden chats and privacy controls",Icons.Outlined.Shield,{});SettingRow("Profile","Username, display name and avatar",Icons.Outlined.Person,{});SettingRow("Notifications","Push and message alerts",Icons.Outlined.Notifications,{});SettingRow("About Gushux","Version and app information",Icons.Outlined.Info,{})}
}
@Composable private fun SettingRow(title:String,subtitle:String,icon:androidx.compose.ui.graphics.vector.ImageVector,click:()->Unit,trailing:String?=null){
 Row(Modifier.fillMaxWidth().clickable{click()}.padding(horizontal=20.dp,vertical=17.dp),verticalAlignment=Alignment.CenterVertically){Icon(icon,null,tint=Gold,modifier=Modifier.size(21.dp));Column(Modifier.weight(1f).padding(start=14.dp)){Text(title,fontSize=14.sp,fontWeight=FontWeight.Medium);Text(subtitle,color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=4.dp))};if(trailing!=null)Text(trailing,color=Muted,fontSize=11.sp)else Icon(Icons.Rounded.ChevronRight,null,tint=Muted)}
}
