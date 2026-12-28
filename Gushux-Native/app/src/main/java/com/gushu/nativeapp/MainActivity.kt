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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.gushu.nativeapp.data.SupabaseAuthRepository
import com.gushu.nativeapp.data.NativeChatRepository
import com.gushu.nativeapp.data.NativeMessage
import com.gushu.nativeapp.data.GushuxSyncWorker
import com.gushu.nativeapp.ui.GushuxTypography
import com.gushu.nativeapp.ui.GushuxFonts
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink=Color(0xFF000000); private val Panel=Color(0xFF050505)
private val Panel2=Color(0xFF0A0A0A); private val Muted=Color(0xFFA1A1AA)
private val Gold=Color(0xFFE7C66F); private val Violet=Color(0xFFB18AFF)
private val Blue=Color(0xFF8CAEFF)

class MainActivity:ComponentActivity(){ override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{GushuxApp()}} }
private enum class Page{Auth,Inbox,Chat,Settings}
@Composable private fun GushuxApp(){
 val context=LocalContext.current
 val auth=remember{SupabaseAuthRepository(context)}
 val repo=remember{NativeChatRepository(context)}
 LaunchedEffect(Unit){ if(auth.currentSession()!=null) GushuxSyncWorker.schedule(context) }
 var page by remember{mutableStateOf(if(auth.currentSession()!=null)Page.Inbox else Page.Auth)}
 var chosen by remember{mutableStateOf<NativeChatRepository.ConversationSummary?>(null)}
 var dark by remember{mutableStateOf(true)}
 MaterialTheme(colorScheme=darkColorScheme(background=Ink,surface=Panel,surfaceVariant=Panel2,primary=Gold,onBackground=Color.White,onSurface=Color.White,onSurfaceVariant=Muted),typography=GushuxTypography){
  Surface(Modifier.fillMaxSize(),color=Ink){
   when(page){
    Page.Auth->AuthScreen{GushuxSyncWorker.schedule(context);page=Page.Inbox}
    Page.Inbox->InboxScreen(repo,{chosen=it;page=Page.Chat},{page=Page.Settings})
    Page.Chat->chosen?.let{ChatScreen(it,repo,auth.currentSession()?.userId.orEmpty()){page=Page.Inbox}}
    Page.Settings->SettingsScreen(dark,{dark=!dark},{auth.signOut();page=Page.Auth}){page=Page.Inbox}
   }
  }
 }
}
@Composable private fun Brand(subtitle:String){
 Column(horizontalAlignment=Alignment.CenterHorizontally){
  Box(Modifier.size(66.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Violet.copy(.25f),Blue.copy(.18f)))).border(1.dp,Color.White.copy(.12f),CircleShape),contentAlignment=Alignment.Center){Icon(Icons.Rounded.Forum,null,tint=Gold,modifier=Modifier.size(30.dp))}
  Text("Gushux",modifier=Modifier.padding(top=13.dp),fontSize=42.sp,fontFamily=GushuxFonts.Display,letterSpacing=(-2).sp)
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
@Composable private fun InboxScreen(repo:NativeChatRepository,open:(NativeChatRepository.ConversationSummary)->Unit,settings:()->Unit){
 var search by remember{mutableStateOf("")}
 var inboxTab by remember{mutableIntStateOf(0)} // 0 all, 1 unread, 2 hidden
 var rows by remember{mutableStateOf(repo.cachedConversations())}
 var loading by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf<String?>(null)}
 val scope=rememberCoroutineScope()
 fun refresh(){if(loading)return;loading=true;scope.launch{try{rows=withContext(Dispatchers.IO){repo.loadConversations()};error=null}catch(t:Throwable){error=t.message?: "Could not refresh"}finally{loading=false}}}
 LaunchedEffect(Unit){refresh()}
 Column(Modifier.fillMaxSize().background(Ink)){
  Row(Modifier.fillMaxWidth().padding(start=21.dp,end=15.dp,top=24.dp,bottom=16.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text("Gushux",fontSize=31.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-1.5).sp);Text("YOUR PRIVATE SPACE",color=Muted,fontSize=9.sp,letterSpacing=2.sp)}
   IconButton(onClick={refresh()}){Icon(Icons.Rounded.Refresh,"Refresh",tint=Muted)}
   IconButton(onClick=settings){Icon(Icons.Outlined.Settings,"Settings",tint=Muted)}
   Box(Modifier.size(38.dp).clip(CircleShape).background(Panel2),contentAlignment=Alignment.Center){Text("H",color=Gold,fontWeight=FontWeight.SemiBold)}
  }
  OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth().padding(horizontal=17.dp),singleLine=true,placeholder={Text("Search conversations",color=Muted,fontSize=13.sp)},leadingIcon={Icon(Icons.Outlined.Search,null,tint=Muted)},shape=RoundedCornerShape(14.dp),colors=OutlinedTextFieldDefaults.colors(unfocusedBorderColor=Color.White.copy(.08f),focusedBorderColor=Gold.copy(.5f),unfocusedContainerColor=Panel,focusedContainerColor=Panel))
  Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   listOf("All", "Unread", "Hidden").forEachIndexed { index, label ->
    val count = when(index) { 1 -> rows.count { it.unread > 0 && !it.hidden }; 2 -> rows.count { it.hidden }; else -> rows.count { !it.hidden } }
    val selected = inboxTab == index
    Row(Modifier.clip(RoundedCornerShape(30.dp)).background(if(selected) Gold.copy(.14f) else Panel2).border(1.dp,if(selected)Gold.copy(.45f) else Color.White.copy(.07f),RoundedCornerShape(30.dp)).clickable { inboxTab=index }.padding(horizontal=13.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
     Text(label,color=if(selected)Gold else Muted,fontSize=11.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal)
     if(count>0) Text("  $count",color=if(selected)Gold else Muted,fontSize=10.sp)
    }
   }
   Spacer(Modifier.weight(1f))
   Text("GUSHUX",color=Muted,fontSize=8.sp,letterSpacing=1.2.sp,modifier=Modifier.align(Alignment.CenterVertically))
  }
  HorizontalDivider(color=Color.White.copy(.07f))
  if(rows.isEmpty()&&loading)Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){CircularProgressIndicator(color=Gold)}
  else if(rows.isEmpty())Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Outlined.ChatBubbleOutline,null,tint=Gold,modifier=Modifier.size(30.dp));Text("Select a conversation",color=Color.White,fontSize=15.sp,modifier=Modifier.padding(top=12.dp));Text(error?: "Your conversations will appear here.",color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=5.dp));TextButton(onClick={refresh()}){Text("Retry",color=Gold)}}}
  else if(rows.none { item -> (when(inboxTab){1 -> !item.hidden && item.unread>0; 2 -> item.hidden; else -> !item.hidden}) && (item.title.contains(search,true)||item.lastMessage.orEmpty().contains(search,true)) }) Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(if(inboxTab==2)Icons.Outlined.VisibilityOff else Icons.Outlined.ChatBubbleOutline,null,tint=Gold,modifier=Modifier.size(30.dp));Text(when(inboxTab){1 -> "No unread conversations";2 -> "No hidden conversations";else -> "No conversations found"},color=Color.White,fontSize=15.sp,modifier=Modifier.padding(top=12.dp));Text(if(inboxTab==0)"Search for a username to start a private chat." else "Conversations matching this filter will appear here.",color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=5.dp))}} else LazyColumn(Modifier.weight(1f)){items(rows.filter{(when(inboxTab){1 -> !it.hidden && it.unread>0; 2 -> it.hidden; else -> !it.hidden})&&(it.title.contains(search,true)||it.lastMessage.orEmpty().contains(search,true))}.sortedByDescending{it.lastMessageAt},key={it.id}){item->
   val tint=if(item.title.hashCode()%2==0)Violet else Blue
   Row(Modifier.fillMaxWidth().clickable{open(item)}.padding(horizontal=16.dp,vertical=16.dp),verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(40.dp).clip(CircleShape).background(tint.copy(.18f)).border(1.dp,tint.copy(.28f),CircleShape),contentAlignment=Alignment.Center){
     Text(item.title.take(1).uppercase(),color=tint,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
     if(!item.avatarUrl.isNullOrBlank()) AsyncImage(model=item.avatarUrl,contentDescription="${item.title} profile photo",modifier=Modifier.fillMaxSize().clip(CircleShape),contentScale=ContentScale.Crop)
    }
    Column(Modifier.weight(1f).padding(start=12.dp)){Text(item.title,fontSize=14.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(item.lastMessage?:"Say hello",color=Muted,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=5.dp))}
    Column(horizontalAlignment=Alignment.End){Text(item.lastMessageAt?.let{formatNativeTime(it)}?:"",color=Muted,fontSize=10.sp);if(item.unread>0){Spacer(Modifier.height(6.dp));Box(Modifier.size(19.dp).clip(CircleShape).background(Gold),contentAlignment=Alignment.Center){Text(item.unread.toString(),color=Ink,fontSize=10.sp,fontWeight=FontWeight.Bold)}}}
   };HorizontalDivider(Modifier.padding(start=82.dp),color=Color.White.copy(.045f))
  }}
  if(error!=null&&rows.isNotEmpty())Text("Offline · showing saved conversations",color=Muted,fontSize=10.sp,modifier=Modifier.align(Alignment.CenterHorizontally).padding(bottom=12.dp))
 }
}
@Composable private fun ChatScreen(chat:NativeChatRepository.ConversationSummary,repo:NativeChatRepository,userId:String,onBack:()->Unit){
 var messages by remember(chat.id){mutableStateOf(repo.cachedMessages(chat.id))}
 var draft by remember(chat.id){mutableStateOf("")}
 var sending by remember{mutableStateOf(false)}
 var loadingOlder by remember{mutableStateOf(false)}
 var hasMoreOlder by remember{mutableStateOf(true)}
 var historyInitialized by remember{mutableStateOf(false)}
 var unreadBoundaryId by remember(chat.id){mutableStateOf<String?>(null)}
 var isAtBottom by remember{mutableStateOf(true)}
 var initialScrollDone by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf<String?>(null)}
 val scope=rememberCoroutineScope()
 val context=LocalContext.current
 val listState=rememberLazyListState()
 LaunchedEffect(chat.id){
  draft=repo.cachedDraft(chat.id).orEmpty()
  val local=repo.cachedMessages(chat.id)
  messages=local
  // Do not re-download an existing chat history every time the user opens it.
  if(local.isEmpty()) try{val firstPage=withContext(Dispatchers.IO){repo.loadLatestMessages(chat.id)};messages=repo.cachedMessages(chat.id);hasMoreOlder=firstPage.size>=100;error=null}
  catch(t:Throwable){error=t.message?: "Offline · showing saved messages"}
  historyInitialized=true
  unreadBoundaryId=messages.firstOrNull{it.senderId!=userId && it.seenAt==null}?.id
  // Foreground near-live sync. Supabase Realtime websocket subscriptions are not wired yet;
  // this cursor-based poll is a safe fallback and never re-downloads full history.
  while(true){
   delay(5000)
   try{
    withContext(Dispatchers.IO){repo.syncIncremental(chat.id)}
    messages=repo.cachedMessages(chat.id)
    error=null
   }catch(t:Throwable){error=t.message?: "Sync paused"}
  }
 }
 LaunchedEffect(draft, chat.id) {
  delay(350)
  withContext(Dispatchers.IO) { repo.saveDraft(chat.id, draft) }
 }
 LaunchedEffect(messages.isNotEmpty()) {
  if(messages.isNotEmpty() && !initialScrollDone) {
   delay(60)
   val last=listState.layoutInfo.totalItemsCount-1
   if(last>=0) listState.scrollToItem(last)
   initialScrollDone=true
  }
 }
 LaunchedEffect(chat.id,messages) {
  snapshotFlow { listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }.toSet() }.collect { visibleIds ->
   val unseen=messages.filter { it.id in visibleIds && it.senderId!=userId && it.seenAt==null }.map { it.id }
   if(unseen.isNotEmpty()) runCatching {
    withContext(Dispatchers.IO) { repo.markMessagesSeen(chat.id,unseen) }
    messages=repo.cachedMessages(chat.id)
   }
  }
 }
 LaunchedEffect(listState) {
  snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index to listState.layoutInfo.totalItemsCount }.collect { (lastVisible,total) ->
   isAtBottom = total==0 || (lastVisible!=null && lastVisible>=total-2)
  }
 }
 LaunchedEffect(chat.id, listState) {
  snapshotFlow { listState.firstVisibleItemIndex }.collect { firstVisible ->
   if (historyInitialized && initialScrollDone && firstVisible <= 1 && messages.isNotEmpty() && hasMoreOlder && !loadingOlder) {
    val oldest = messages.first().createdAt
    loadingOlder = true
    try {
     val older = withContext(Dispatchers.IO) { repo.loadOlderMessages(chat.id, oldest, 100) }
     val updated = repo.cachedMessages(chat.id)
     val added = (updated.size - messages.size).coerceAtLeast(0)
     messages = updated
     hasMoreOlder = older.size >= 100
     if (added > 0) listState.scrollToItem(firstVisible + added)
    } catch (t: Throwable) {
     error = t.message ?: "Could not load older messages"
     hasMoreOlder = false
    } finally { loadingOlder = false }
   }
  }
 }
 var lastMessageId by remember(chat.id){mutableStateOf<String?>(null)}
 LaunchedEffect(messages.lastOrNull()?.id) {
  val latestId=messages.lastOrNull()?.id
  if(latestId!=null && lastMessageId!=null && latestId!=lastMessageId && isAtBottom) { delay(50); val last=listState.layoutInfo.totalItemsCount-1; if(last>=0) listState.animateScrollToItem(last) }
  if(latestId!=null) lastMessageId=latestId
 }
 Column(Modifier.fillMaxSize().background(Ink)){
  Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
   IconButton(onClick=onBack){Icon(Icons.AutoMirrored.Rounded.ArrowBack,"Back")}
   Box(Modifier.size(37.dp).clip(CircleShape).background(Violet.copy(.2f)),contentAlignment=Alignment.Center){
    Text(chat.title.take(1).uppercase(),color=Violet)
    if(!chat.avatarUrl.isNullOrBlank()) AsyncImage(model=chat.avatarUrl,contentDescription="${chat.title} profile photo",modifier=Modifier.fillMaxSize().clip(CircleShape),contentScale=ContentScale.Crop)
   }
   Column(Modifier.weight(1f).padding(start=10.dp)){Text(chat.title,fontSize=14.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis);Text("Private conversation",fontSize=10.sp,color=Muted,maxLines=1)}
   IconButton(onClick={scope.launch{try{withContext(Dispatchers.IO){repo.loadLatestMessages(chat.id)};messages=repo.cachedMessages(chat.id)}catch(t:Throwable){error=t.message}}}){Icon(Icons.Rounded.Refresh,"Refresh messages",tint=Muted)}
   IconButton(onClick={}){Icon(Icons.Outlined.MoreVert,"More",tint=Muted)}
  }
  HorizontalDivider(color=Color.White.copy(.07f))
  if(loadingOlder) LinearProgressIndicator(Modifier.fillMaxWidth(),color=Gold,trackColor=Panel2)
  if(error!=null)Text("Offline cache · $error",color=Muted,fontSize=10.sp,modifier=Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=6.dp))
  if(messages.isEmpty())Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Outlined.Lock,null,tint=Gold,modifier=Modifier.size(26.dp));Text("Your conversation stays private",color=Muted,fontSize=12.sp,modifier=Modifier.padding(top=9.dp));Text("Send the first message.",color=Muted,fontSize=10.sp,modifier=Modifier.padding(top=5.dp))}}
  else Box(Modifier.weight(1f).fillMaxWidth()) {
   LazyColumn(state=listState,modifier=Modifier.fillMaxSize().padding(horizontal=12.dp)) {
    itemsIndexed(messages,key={_,m->m.id}){index,m->
     val previous=messages.getOrNull(index-1)
     if(previous==null || !sameNativeDay(previous.createdAt,m.createdAt)) Box(Modifier.fillMaxWidth().padding(vertical=13.dp),contentAlignment=Alignment.Center) {
      Text(nativeDayLabel(m.createdAt),modifier=Modifier.clip(RoundedCornerShape(20.dp)).background(Panel2).border(1.dp,Color.White.copy(.07f),RoundedCornerShape(20.dp)).padding(horizontal=12.dp,vertical=6.dp),fontSize=10.sp,color=Muted)
     }
     if(unreadBoundaryId==m.id) Box(Modifier.fillMaxWidth().padding(vertical=9.dp),contentAlignment=Alignment.Center) {
      Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){HorizontalDivider(Modifier.weight(1f),color=Violet.copy(.55f));Text("  UNREAD MESSAGES  ",fontSize=9.sp,color=Violet,fontWeight=FontWeight.SemiBold);HorizontalDivider(Modifier.weight(1f),color=Violet.copy(.55f))}
     }
     val mine=m.senderId==userId
     Row(Modifier.fillMaxWidth(),horizontalArrangement=if(mine)Arrangement.End else Arrangement.Start){
      Column(Modifier.widthIn(max=300.dp).padding(vertical=4.dp).clip(RoundedCornerShape(17.dp)).background(if(mine)Color(0xFF24201A)else Panel2).border(1.dp,if(mine)Gold.copy(.18f)else Color.White.copy(.06f),RoundedCornerShape(17.dp)).padding(horizontal=13.dp,vertical=9.dp)){
       Text(m.body.orEmpty(),fontSize=14.sp,color=Color.White)
       Row(Modifier.align(Alignment.End),verticalAlignment=Alignment.CenterVertically){Text(formatNativeTime(m.createdAt),fontSize=9.sp,color=Muted);if(mine)Text(if(m.deliveryState=="sending")" · Sending" else if(m.seenAt!=null)" · Seen" else " · Sent",fontSize=9.sp,color=if(m.deliveryState=="sending")Muted else if(m.seenAt!=null)Violet else Gold)}
      }
     }
    }
   }
   if(!isAtBottom && messages.isNotEmpty()) FloatingActionButton(onClick={scope.launch{val last=listState.layoutInfo.totalItemsCount-1;if(last>=0)listState.animateScrollToItem(last)}},modifier=Modifier.align(Alignment.BottomEnd).padding(16.dp).size(48.dp),containerColor=Gold,contentColor=Ink) { Icon(Icons.Rounded.KeyboardArrowDown,"Move to latest messages") }
  }
  Row(Modifier.fillMaxWidth().padding(11.dp).clip(RoundedCornerShape(21.dp)).background(Panel2).padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically){
   IconButton(onClick={}){Icon(Icons.Outlined.Add,"Attach",tint=Muted)}
   TextField(draft,{draft=it},modifier=Modifier.weight(1f),placeholder={Text("Message...",color=Muted,fontSize=13.sp)},maxLines=4,colors=TextFieldDefaults.colors(focusedContainerColor=Color.Transparent,unfocusedContainerColor=Color.Transparent,focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent))
   IconButton(enabled=draft.isNotBlank()&&!sending,onClick={
    val text=draft;draft="";repo.clearDraft(chat.id);sending=true
    scope.launch{try{
     val sent=repo.sendText(chat.id,text)
     messages=(messages.filterNot{it.id==sent.id}+sent).sortedWith(compareBy<NativeMessage>{it.createdAt}.thenBy{it.id})
     launch{withContext(Dispatchers.IO){repo.flushOutbox()};GushuxSyncWorker.enqueueImmediate(context);messages=repo.cachedMessages(chat.id)}
     error=null
    }catch(t:Throwable){draft=text;error=t.message?: "Could not save message"}
    finally{sending=false}}
   }){Icon(Icons.AutoMirrored.Rounded.Send,"Send",tint=if(draft.isNotBlank())Gold else Muted)}
  }
 }
}
private fun formatNativeTime(epoch:Long):String=SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(epoch))
private fun sameNativeDay(a:Long,b:Long):Boolean = Instant.ofEpochMilli(a).atZone(ZoneId.systemDefault()).toLocalDate()==Instant.ofEpochMilli(b).atZone(ZoneId.systemDefault()).toLocalDate()
private fun nativeDayLabel(epoch:Long):String {
 val date=Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()).toLocalDate()
 val today=LocalDate.now(ZoneId.systemDefault())
 return when(date){today->"TODAY";today.minusDays(1)->"YESTERDAY";else->date.format(DateTimeFormatter.ofPattern("d MMMM yyyy",Locale.getDefault())).uppercase(Locale.getDefault())}
}
@Composable private fun SettingsScreen(dark:Boolean,toggle:()->Unit,signOut:()->Unit,back:()->Unit){
 Column(Modifier.fillMaxSize().background(Ink)){Row(Modifier.fillMaxWidth().height(62.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=back){Icon(Icons.AutoMirrored.Rounded.ArrowBack,"Back")};Text("Settings",fontSize=20.sp,fontWeight=FontWeight.SemiBold)};HorizontalDivider(color=Color.White.copy(.07f));SettingRow("Appearance","Switch app theme",Icons.Outlined.DarkMode,toggle,if(dark)"Dark" else "Light");SettingRow("Privacy & security","PIN, hidden chats and privacy controls",Icons.Outlined.Shield,{});SettingRow("Profile","Username, display name and avatar",Icons.Outlined.Person,{});SettingRow("Notifications","Push and message alerts",Icons.Outlined.Notifications,{});SettingRow("Sign out","Sign out of this device",Icons.Outlined.Logout,signOut)}
}
@Composable private fun SettingRow(title:String,subtitle:String,icon:androidx.compose.ui.graphics.vector.ImageVector,click:()->Unit,trailing:String?=null){
 Row(Modifier.fillMaxWidth().clickable{click()}.padding(horizontal=20.dp,vertical=17.dp),verticalAlignment=Alignment.CenterVertically){Icon(icon,null,tint=Gold,modifier=Modifier.size(21.dp));Column(Modifier.weight(1f).padding(start=14.dp)){Text(title,fontSize=14.sp,fontWeight=FontWeight.Medium);Text(subtitle,color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=4.dp))};if(trailing!=null)Text(trailing,color=Muted,fontSize=11.sp)else Icon(Icons.Rounded.ChevronRight,null,tint=Muted)}
}
