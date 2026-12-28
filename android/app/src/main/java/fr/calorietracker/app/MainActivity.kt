package fr.calorietracker.app

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

private val Ink=Color(0xFF101510)
private val Panel=Color(0xFF1B241D)
private val Lime=Color(0xFFB7F36B)
private val Muted=Color(0xFF9BA99C)
private val Meals=listOf("Petit-déjeuner","Déjeuner","Collation","Dîner")

class MainActivity:ComponentActivity(){
 private lateinit var db:CalorieDatabase
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState); db=CalorieDatabase.get(this)
  window.statusBarColor=android.graphics.Color.rgb(16,21,16)
  window.navigationBarColor=android.graphics.Color.rgb(16,21,16)
  setContent { MaterialTheme(colorScheme=darkColorScheme(background=Ink,surface=Panel,primary=Lime,onPrimary=Ink,onBackground=Color(0xFFF4F7F1),onSurface=Color(0xFFF4F7F1),secondary=Color(0xFF83D8C2))){ Tracker(db,
   {e->lifecycleScope.launch(Dispatchers.IO){db.foodDao().insert(e);CaloriesWidgetProvider.updateAll(this@MainActivity)}},
   {e->lifecycleScope.launch(Dispatchers.IO){db.foodDao().delete(e);CaloriesWidgetProvider.updateAll(this@MainActivity)}},
   {g->lifecycleScope.launch(Dispatchers.IO){db.foodDao().setGoal(g);CaloriesWidgetProvider.updateAll(this@MainActivity)}}
  )} }
 }
}

@Composable private fun ProductPhoto(url:String,name:String){
 val bitmap by produceState<Bitmap?>(initialValue=null,key1=url){
  value=withContext(Dispatchers.IO){
   try { URL(url).openStream().use { BitmapFactory.decodeStream(it) } } catch (_:Exception) { null }
  }
 }
 if(bitmap!=null){
  Image(bitmap=bitmap!!.asImageBitmap(),contentDescription="Photo de "+name,modifier=Modifier.size(88.dp),contentScale=ContentScale.Crop)
 }else{
  Surface(modifier=Modifier.size(88.dp),shape=RoundedCornerShape(12.dp),color=Color(0xFF29352B)){
   Box(contentAlignment=Alignment.Center){Icon(Icons.Rounded.Restaurant,contentDescription=null,tint=Muted)}
  }
 }
}

@Composable private fun Tracker(db:CalorieDatabase,add:(FoodEntry)->Unit,remove:(FoodEntry)->Unit,setGoal:(Int)->Unit){
 val today=LocalDate.now().toString()
 val all by db.foodDao().observeAll().collectAsStateWithLifecycle(emptyList())
 val goal by db.foodDao().observeGoal().collectAsStateWithLifecycle(2500)
 val context=LocalContext.current
 val scope= rememberCoroutineScope()
 var tab by remember{mutableIntStateOf(0)}
 var showAdd by remember{mutableStateOf(false)}
 var historyDate by remember{mutableStateOf(today)}
 var search by remember{mutableStateOf("")}
 var searching by remember{mutableStateOf(false)}
 var results by remember{mutableStateOf<List<JSONObject>>(emptyList())}
 var searchError by remember{mutableStateOf("")}
 val todayEntries=all.filter{it.date==today}
 val todayKcal=todayEntries.sumOf{it.kcal}
 val protein=todayEntries.sumOf{it.protein}; val carbs=todayEntries.sumOf{it.carbs}; val fat=todayEntries.sumOf{it.fat}
 val days=remember(all){all.groupBy{it.date}.mapValues{it.value.sumOf{e->e.kcal}}}
 Scaffold(containerColor=Ink,bottomBar={NavigationBar(containerColor=Panel){listOf("Aujourd’hui","Historique","Stats","Exporter").forEachIndexed{i,label->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Icon(when(i){0->Icons.Rounded.Restaurant;1->Icons.Rounded.CalendarMonth;2->Icons.Rounded.BarChart;else->Icons.Rounded.FileDownload},null)},label={Text(label,fontSize=10.sp)})}}},floatingActionButton={if(tab==0)FloatingActionButton(onClick={showAdd=true},containerColor=Lime,contentColor=Ink){Icon(Icons.Rounded.Add,"Ajouter")}}){pad->
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Spacer(Modifier.height(8.dp));Text("NUTRI / DAILY",color=Lime,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Text(listOf("Ton carnet alimentaire","Ton historique","Tes tendances","Tes données, à toi.")[tab],fontSize=28.sp,fontWeight=FontWeight.ExtraBold);Text(LocalDate.now().let{it.dayOfWeek.getDisplayName(TextStyle.FULL,Locale.FRENCH)+" "+it.dayOfMonth+" "+it.month.getDisplayName(TextStyle.FULL,Locale.FRENCH)},color=Muted)}
  when(tab){
   0 -> {
    item {
     Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(24.dp)) {
      Column(Modifier.fillMaxWidth().padding(20.dp)) {
       Text("CONSOMMÉ AUJOURD’HUI",color=Muted,fontSize=11.sp,letterSpacing=1.3.sp)
       Row(verticalAlignment=Alignment.Bottom) {
        Text(todayKcal.toString(),color=Lime,fontSize=46.sp,fontWeight=FontWeight.ExtraBold)
        Text(" kcal",color=Muted,modifier=Modifier.padding(bottom=9.dp))
       }
       Text(if(goal-todayKcal>=0) "${goal-todayKcal} kcal restantes" else "${todayKcal-goal} kcal au-dessus de l’objectif",color=Lime,fontWeight=FontWeight.SemiBold)
       LinearProgressIndicator(progress={(todayKcal.toFloat()/goal.coerceAtLeast(1)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().padding(vertical=13.dp).height(8.dp),color=Lime,trackColor=Color(0xFF354137))
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
        Text("Objectif",color=Muted); Text(goal.toString()+" kcal",fontWeight=FontWeight.Bold)
       }
      }
     }
    }
    item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     Macro("Protéines",protein,Color(0xFF83D8C2),Modifier.weight(1f))
     Macro("Glucides",carbs,Color(0xFFF3C66B),Modifier.weight(1f))
     Macro("Lipides",fat,Color(0xFFC5A6F7),Modifier.weight(1f))
    } }
    item {
     var goalText by remember(goal) { mutableStateOf(goal.toString()) }
     Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
      Column(Modifier.padding(14.dp)) {
       Text("OBJECTIF QUOTIDIEN",fontWeight=FontWeight.Bold,color=Muted,fontSize=11.sp)
       Row(verticalAlignment=Alignment.CenterVertically) {
        OutlinedTextField(goalText,{goalText=it.filter(Char::isDigit)},modifier=Modifier.weight(1f),singleLine=true,label={Text("Calories / jour")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        Spacer(Modifier.width(8.dp))
        Button(onClick={setGoal(goalText.toIntOrNull()?.coerceIn(500,15000)?:goal)},colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)){Text("OK")}
       }
      }
     }
    }
    item { SectionTitle("Repas de la journée",todayEntries.size.toString()+" aliment(s)") }
    if(todayEntries.isEmpty()) item { EmptyCard("🍽️","Ton journal est vide","Ajoute un aliment avec le bouton +") }
    Meals.forEach { meal ->
     val group=todayEntries.filter{it.meal==meal}
     if(group.isNotEmpty()) {
      item { Text(meal+" · "+group.sumOf{it.kcal}+" kcal",color=Lime,fontWeight=FontWeight.Bold) }
      items(group,key={it.id}) { entry -> FoodRow(entry){remove(entry)} }
     }
    }
    item { SectionTitle("Recherche de produits","Open Food Facts") }
    item {
     Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
      Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
       Row(verticalAlignment=Alignment.CenterVertically) {
        OutlinedTextField(search,{search=it},modifier=Modifier.weight(1f),singleLine=true,label={Text("Nom, marque ou produit")})
        Spacer(Modifier.width(6.dp))
        Button(enabled=!searching&&search.isNotBlank(),onClick={
         searching=true;searchError=""
         scope.launch { try { results=searchOpenFoodFacts(search) } catch(e:Exception) { searchError="Recherche impossible. Vérifie ta connexion." } finally { searching=false } }
        },colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)){Text("Chercher")}
       }
       if(searching) LinearProgressIndicator(Modifier.fillMaxWidth())
       if(searchError.isNotEmpty()) Text(searchError,color=Color(0xFFFFB4AB))
       Text("Valeurs nutritionnelles déclarées pour 100 g.",color=Muted,fontSize=11.sp)
      }
     }
    }
    items(results) { product -> ProductCard(product,add,today) }
   }
   1 -> {
    item {
     Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
      Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
       Text("CHOISIR UNE DATE",color=Muted,fontWeight=FontWeight.Bold,fontSize=11.sp)
       OutlinedTextField(historyDate,{historyDate=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Date (AAAA-MM-JJ)")})
       Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick={historyDate=LocalDate.now().minusDays(1).toString()}){Text("Hier")}
        OutlinedButton(onClick={historyDate=today}){Text("Aujourd’hui")}
       }
      }
     }
    }
    val selected=all.filter{it.date==historyDate}
    val sum=selected.sumOf{it.kcal}
    item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     StatCard("Calories",sum.toString()+" kcal",Modifier.weight(1f))
     StatCard("Aliments",selected.size.toString(),Modifier.weight(1f))
    } }
    if(selected.isEmpty()) item { EmptyCard("📅","Aucune entrée","Aucun aliment enregistré pour cette date.") }
    else items(selected,key={it.id}) { entry -> FoodRow(entry){remove(entry)} }
   }
   2 -> {
    val last=(6 downTo 0).map{LocalDate.now().minusDays(it.toLong())}
    val vals=last.map{it to (days[it.toString()]?:0)}
    val active=vals.filter{it.second>0}
    val average=if(active.isEmpty()) 0 else active.sumOf{it.second}/active.size
    item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     StatCard("Moyenne / jour",average.toString()+" kcal",Modifier.weight(1f))
     StatCard("Jours suivis",active.size.toString(),Modifier.weight(1f))
    } }
    item {
     Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
      Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(13.dp)) {
       Text("7 DERNIERS JOURS",color=Muted,fontWeight=FontWeight.Bold,fontSize=11.sp)
       vals.forEach { (date,value) ->
        Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
         Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
          Text(date.dayOfWeek.getDisplayName(TextStyle.SHORT,Locale.FRENCH)+" "+date.dayOfMonth,color=Muted)
          Text(value.toString()+" kcal",fontWeight=FontWeight.Bold)
         }
         LinearProgressIndicator(progress={(value.toFloat()/goal.coerceAtLeast(1)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(8.dp),color=Color(0xFF83D8C2),trackColor=Color(0xFF354137))
        }
       }
      }
     }
    }
    item { Text("Objectif : "+goal+" kcal par jour",color=Muted) }
   }
   else -> {
    item {
     Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
      Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
       Text("EXPORT COMPLET",fontWeight=FontWeight.Bold,color=Lime)
       Text("Partage ton carnet alimentaire en CSV pour un tableur ou en texte pour l’archiver.",color=Muted)
       Button(onClick={shareExport(context,all,goal,true)},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)) {
        Icon(Icons.Rounded.TableChart,null); Spacer(Modifier.width(8.dp)); Text("Exporter en CSV")
       }
       OutlinedButton(onClick={shareExport(context,all,goal,false)},modifier=Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Description,null); Spacer(Modifier.width(8.dp)); Text("Exporter en TXT")
       }
       Text(all.size.toString()+" entrées · "+days.size+" journées · données stockées localement",color=Muted,fontSize=12.sp)
      }
     }
    }
   }
  }
  item{Spacer(Modifier.height(20.dp));Text("Valeurs nutritionnelles indicatives. Les produits emballés proviennent des données Open Food Facts.",color=Muted,fontSize=10.sp)}
 }
}
 if(showAdd)AddFoodDialog(onDismiss={showAdd=false},onSave={entry->add(entry);showAdd=false})
}

@Composable private fun SectionTitle(title:String,detail:String){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(title,fontSize=18.sp,fontWeight=FontWeight.Bold);Text(detail,color=Muted,fontSize=11.sp)}}
@Composable private fun Macro(title:String,value:Double,color:Color,modifier:Modifier){Card(modifier,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(17.dp)){Column(Modifier.padding(12.dp)){Text(title,color=Muted,fontSize=11.sp);Text(value.toInt().toString()+" g",color=color,fontSize=19.sp,fontWeight=FontWeight.Bold)}}}
@Composable private fun StatCard(label:String,value:String,modifier:Modifier){Card(modifier,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(17.dp)){Column(Modifier.padding(15.dp)){Text(label,color=Muted,fontSize=11.sp);Text(value,fontSize=21.sp,fontWeight=FontWeight.Bold,color=Lime)}}}
@Composable private fun EmptyCard(emoji:String,title:String,detail:String){Card(colors=CardDefaults.cardColors(containerColor=Panel)){Column(Modifier.fillMaxWidth().padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(emoji,fontSize=30.sp);Text(title,fontWeight=FontWeight.Bold);Text(detail,color=Muted,fontSize=12.sp)}}}
@Composable private fun FoodRow(e:FoodEntry,onDelete:()->Unit){Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp)){Row(Modifier.fillMaxWidth().padding(horizontal=13.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(e.name,fontWeight=FontWeight.SemiBold);Text(e.meal+" · "+e.time+" · "+e.grams.toInt()+" g",color=Muted,fontSize=11.sp)};Text(e.kcal.toString()+" kcal",color=Lime,fontWeight=FontWeight.Bold);IconButton(onClick=onDelete){Icon(Icons.Rounded.DeleteOutline,"Supprimer",tint=Muted)}}}}

@Composable private fun AddFoodDialog(onDismiss:()->Unit,onSave:(FoodEntry)->Unit){
 var mode by remember{mutableIntStateOf(0)};var selected by remember{mutableIntStateOf(0)};var unitIndex by remember{mutableIntStateOf(0)}
 var quantity by remember{mutableStateOf("1")};var meal by remember{mutableStateOf("Déjeuner")};var time by remember{mutableStateOf(LocalTime.now().toString().take(5))}
 var name by remember{mutableStateOf("")};var grams by remember{mutableStateOf("100")};var kcal by remember{mutableStateOf("")};var p by remember{mutableStateOf("0")};var c by remember{mutableStateOf("0")};var f by remember{mutableStateOf("0")}
 var expandedMeal by remember{mutableStateOf(false)};var expandedFood by remember{mutableStateOf(false)};var expandedUnit by remember{mutableStateOf(false)}
 val food=foodCatalog[selected];val unit=food.units[unitIndex.coerceIn(0,food.units.lastIndex)];val g=(quantity.toDoubleOrNull()?.coerceAtLeast(.1)?:1.0)*unit.grams
 AlertDialog(onDismissRequest=onDismiss,title={Text("Ajouter un aliment")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(mode==0,{mode=0},label={Text("Catalogue")});FilterChip(mode==1,{mode=1},label={Text("Manuel")})}
 if(mode==0){Box{OutlinedButton(onClick={expandedFood=true},modifier=Modifier.fillMaxWidth()){Text(food.name)};DropdownMenu(expandedFood,{expandedFood=false}){foodCatalog.forEachIndexed{i,item->DropdownMenuItem(text={Text(item.name)},onClick={selected=i;unitIndex=0;expandedFood=false})}}};Row(verticalAlignment=Alignment.CenterVertically){OutlinedTextField(quantity,{quantity=it},modifier=Modifier.weight(1f),label={Text("Quantité")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal));Spacer(Modifier.width(6.dp));Box{OutlinedButton(onClick={expandedUnit=true}){Text(unit.label)};DropdownMenu(expandedUnit,{expandedUnit=false}){food.units.forEachIndexed{i,u->DropdownMenuItem(text={Text(u.label)},onClick={unitIndex=i;expandedUnit=false})}}}};Text(food.kcal.toInt().toString()+" kcal / 100 g · environ "+g.toInt()+" g",color=Muted,fontSize=11.sp)}
 else{OutlinedTextField(name,{name=it},label={Text("Aliment")},singleLine=true);OutlinedTextField(grams,{grams=it},label={Text("Quantité (g)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal));OutlinedTextField(kcal,{kcal=it},label={Text("Calories (kcal)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){OutlinedTextField(p,{p=it},modifier=Modifier.weight(1f),label={Text("Prot.")},singleLine=true);OutlinedTextField(c,{c=it},modifier=Modifier.weight(1f),label={Text("Gluc.")},singleLine=true);OutlinedTextField(f,{f=it},modifier=Modifier.weight(1f),label={Text("Lip.")},singleLine=true)}}
 Box{OutlinedButton(onClick={expandedMeal=true},modifier=Modifier.fillMaxWidth()){Text(meal)};DropdownMenu(expandedMeal,{expandedMeal=false}){Meals.forEach{DropdownMenuItem(text={Text(it)},onClick={meal=it;expandedMeal=false})}}}
 OutlinedTextField(time,{time=it},label={Text("Heure (HH:MM)")},singleLine=true)
 }},confirmButton={Button(onClick={if(mode==0){val factor=g/100;onSave(FoodEntry(name=food.name,grams=g,kcal=(food.kcal*factor).toInt(),protein=food.protein*factor,carbs=food.carbs*factor,fat=food.fat*factor,meal=meal,date=LocalDate.now().toString(),time=time))}else{val weight=grams.toDoubleOrNull()?:100.0;onSave(FoodEntry(name=name.trim(),grams=weight,kcal=kcal.toIntOrNull()?:0,protein=p.toDoubleOrNull()?:0.0,carbs=c.toDoubleOrNull()?:0.0,fat=f.toDoubleOrNull()?:0.0,meal=meal,date=LocalDate.now().toString(),time=time))}},enabled=if(mode==0)quantity.toDoubleOrNull()!=null else name.isNotBlank()&&kcal.toIntOrNull()!=null,colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)){Text("Ajouter")}},dismissButton={TextButton(onClick=onDismiss){Text("Annuler")}})
}

@Composable private fun ProductCard(product:JSONObject,onAdd:(FoodEntry)->Unit,date:String){
 val n=product.optJSONObject("nutriments")?:JSONObject()
 val name=product.optString("product_name","Produit");val brand=product.optString("brands","")
 val kcal=n.optDouble("energy-kcal_100g",Double.NaN)
 if(kcal.isNaN())return
 var grams by remember(product){mutableStateOf(product.optDouble("serving_quantity",100.0).toInt().toString())}
 var meal by remember{mutableStateOf("Déjeuner")}
 val imageUrl=product.optString("image_front_small_url").ifBlank{product.optString("image_front_url").ifBlank{product.optString("image_url")}}
 Card(colors=CardDefaults.cardColors(containerColor=Panel)){Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   if(imageUrl.isNotBlank()){ProductPhoto(imageUrl,name)}
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(name,fontWeight=FontWeight.Bold);if(brand.isNotBlank())Text(brand,color=Muted,fontSize=11.sp);Text(kcal.toInt().toString()+" kcal / 100 g",color=Lime,fontWeight=FontWeight.SemiBold,fontSize=12.sp)}
  }
  Text("P "+n.optDouble("proteins_100g",0.0).toInt()+" g · G "+n.optDouble("carbohydrates_100g",0.0).toInt()+" g · L "+n.optDouble("fat_100g",0.0).toInt()+" g",color=Muted,fontSize=11.sp)
  OutlinedTextField(grams,{grams=it},modifier=Modifier.fillMaxWidth(),label={Text("Quantité en g")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
  Row(verticalAlignment=Alignment.CenterVertically){Text("Repas : "+meal,color=Muted,modifier=Modifier.weight(1f));Button(onClick={val g=grams.toDoubleOrNull()?:100.0;val factor=g/100;onAdd(FoodEntry(name=name,grams=g,kcal=(kcal*factor).toInt(),protein=n.optDouble("proteins_100g",0.0)*factor,carbs=n.optDouble("carbohydrates_100g",0.0)*factor,fat=n.optDouble("fat_100g",0.0)*factor,meal=meal,date=date,time=LocalTime.now().toString().take(5)))},colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)){Text("Ajouter")}}
  Row{Meals.forEach{FilterChip(selected=meal==it,onClick={meal=it},label={Text(it,fontSize=9.sp)})}}
 }}
}

private suspend fun searchOpenFoodFacts(query:String):List<JSONObject> = withContext(Dispatchers.IO){
 val url=URL("https://world.openfoodfacts.org/cgi/search.pl?search_terms="+URLEncoder.encode(query,"UTF-8")+"&search_simple=1&action=process&json=1&page_size=20&fields=product_name,brands,nutriments,quantity,serving_quantity,image_front_small_url,image_front_url,image_url")
 val connection=url.openConnection() as HttpURLConnection
 try{connection.connectTimeout=10000;connection.readTimeout=12000;connection.setRequestProperty("User-Agent","CalorieTrackerAndroid/2.0");val body=connection.inputStream.bufferedReader().use{it.readText()};val array=JSONObject(body).optJSONArray("products")?:JSONArray();(0 until array.length()).mapNotNull{array.optJSONObject(it)}.filter{it.optJSONObject("nutriments")?.has("energy-kcal_100g")==true}}finally{connection.disconnect()}
}

private fun shareExport(context:android.content.Context,entries:List<FoodEntry>,goal:Int,csv:Boolean){
 val rows=entries.sortedWith(compareBy<FoodEntry>{it.date}.thenBy{it.time})
 val text=if(csv){(listOf("date;repas;heure;aliment;grammes;kcal;proteines_g;glucides_g;lipides_g")+rows.map{listOf(it.date,it.meal,it.time,it.name,it.grams,it.kcal,it.protein,it.carbs,it.fat).joinToString(";"){"\""+it.toString().replace("\"","\\\"")+"\""}}).joinToString("\n")}else{buildString{append("CARNET ALIMENTAIRE\nObjectif quotidien : "+goal+" kcal\n\n");rows.groupBy{it.date}.forEach{(date,items)->append(date+"\n");items.forEach{append(" - "+it.meal+" "+it.time+" : "+it.name+" ("+it.grams+" g) — "+it.kcal+" kcal\n")};append("Total : "+items.sumOf{it.kcal}+" kcal\n\n")}}}
 val intent=Intent(Intent.ACTION_SEND).apply{type=if(csv)"text/csv" else "text/plain";putExtra(Intent.EXTRA_SUBJECT,if(csv)"Mon carnet alimentaire.csv" else "Mon carnet alimentaire.txt");putExtra(Intent.EXTRA_TEXT,text)}
 context.startActivity(Intent.createChooser(intent,"Exporter mon carnet"))
}
