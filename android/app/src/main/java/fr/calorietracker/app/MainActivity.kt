package fr.calorietracker.app
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
private val Ink=Color(0xFF101510)
private val Panel=Color(0xFF1B241D)
private val Lime=Color(0xFFB7F36B)
private val Muted=Color(0xFF9BA99C)
class MainActivity:ComponentActivity(){
 private lateinit var db:CalorieDatabase
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);db=CalorieDatabase.get(this)
 window.statusBarColor=android.graphics.Color.rgb(16,21,16);window.navigationBarColor=android.graphics.Color.rgb(16,21,16)
 setContent { MaterialTheme(colorScheme=darkColorScheme(background=Ink,surface=Panel,primary=Lime,onPrimary=Ink,onBackground=Color(0xFFF4F7F1),onSurface=Color(0xFFF4F7F1),secondary=Color(0xFF83D8C2))){Tracker(db,{e->lifecycleScope.launch(Dispatchers.IO){db.foodDao().insert(e);CaloriesWidgetProvider.updateAll(this@MainActivity)}},{e->lifecycleScope.launch(Dispatchers.IO){db.foodDao().delete(e);CaloriesWidgetProvider.updateAll(this@MainActivity)}},{g->lifecycleScope.launch(Dispatchers.IO){db.foodDao().setGoal(g);CaloriesWidgetProvider.updateAll(this@MainActivity)}})} }
 }
}
@Composable private fun Tracker(db:CalorieDatabase,add:(FoodEntry)->Unit,remove:(FoodEntry)->Unit,setGoal:(Int)->Unit){
 val today=LocalDate.now().toString()
 val entries by db.foodDao().observeDay(today).collectAsStateWithLifecycle(emptyList())
 val goal by db.foodDao().observeGoal().collectAsStateWithLifecycle(2000)
 val kcal=entries.sumOf{it.kcal};val protein=entries.sumOf{it.protein};val carbs=entries.sumOf{it.carbs};val fat=entries.sumOf{it.fat}
 var tab by remember{mutableIntStateOf(0)};var showAdd by remember{mutableStateOf(false)}
 Scaffold(containerColor=Ink,bottomBar={NavigationBar(containerColor=Panel){NavigationBarItem(tab==0,{tab=0},{Icon(Icons.Rounded.Restaurant,null)},label={Text("Journal")});NavigationBarItem(tab==1,{tab=1},{Icon(Icons.Rounded.BarChart,null)},label={Text("Objectif")})}},floatingActionButton={FloatingActionButton(onClick={showAdd=true},containerColor=Lime,contentColor=Ink){Icon(Icons.Rounded.Add,"Ajouter")}}){pad->
 LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
 item{Spacer(Modifier.height(12.dp));Text("NUTRITION · QUOTIDIEN",color=Lime,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Text(if(tab==0)"Bonjour 👋" else "Ton objectif",fontSize=30.sp,fontWeight=FontWeight.Bold);Text(LocalDate.now().let{"${it.dayOfWeek.getDisplayName(TextStyle.FULL,Locale.FRENCH)} ${it.dayOfMonth} ${it.month.getDisplayName(TextStyle.FULL,Locale.FRENCH)}"},color=Muted)}
 if(tab==0){
 item{Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(26.dp)){Column(Modifier.fillMaxWidth().padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("CONSOMMÉES AUJOURD'HUI",color=Muted,fontSize=11.sp,letterSpacing=1.4.sp);Text(kcal.toString(),color=Lime,fontSize=48.sp,fontWeight=FontWeight.ExtraBold);Text("sur $goal kcal",color=Muted);LinearProgressIndicator(progress={(kcal.toFloat()/goal.coerceAtLeast(1)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().padding(vertical=14.dp).height(8.dp),color=Lime,trackColor=Color(0xFF354137));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Restantes : ${goal-kcal} kcal");Text("Objectif : $goal kcal")}}}}
 item{Text("TES MACROS",color=Muted,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=1.4.sp)}
 item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Macro("Protéines",protein,Color(0xFF83D8C2),Modifier.weight(1f));Macro("Glucides",carbs,Color(0xFFF3C66B),Modifier.weight(1f));Macro("Lipides",fat,Color(0xFFC5A6F7),Modifier.weight(1f))}}
 item{Text("JOURNAL ALIMENTAIRE",color=Muted,fontSize=12.sp,fontWeight=FontWeight.Bold)}
 if(entries.isEmpty())item{Card(colors=CardDefaults.cardColors(containerColor=Panel)){Column(Modifier.fillMaxWidth().padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("🍽️",fontSize=30.sp);Text("Ton journal est vide",fontWeight=FontWeight.Bold);Text("Ajoute ton premier aliment avec le bouton +",color=Muted)}}}
 items(entries,key={it.id}){e->Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp)){Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(e.name,fontWeight=FontWeight.SemiBold);Text("${e.meal} · ${e.grams.toInt()} g",color=Muted,fontSize=12.sp)};Text("${e.kcal} kcal",color=Lime,fontWeight=FontWeight.Bold);TextButton(onClick={remove(e)}){Text("×")}}}}
 }else{
 item{var text by remember(goal){mutableStateOf(goal.toString())};Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(22.dp)){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Text("OBJECTIF CALORIQUE",color=Muted,fontSize=12.sp,fontWeight=FontWeight.Bold);OutlinedTextField(text,{text=it.filter(Char::isDigit)},label={Text("Calories par jour")},singleLine=true);Button(onClick={setGoal(text.toIntOrNull()?.coerceIn(500,10000)?:goal)},colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)){Text("Enregistrer")}}}}
 item{Text("BILAN DU JOUR",color=Muted,fontWeight=FontWeight.Bold)};item{Text("$kcal kcal · ${entries.size} aliments",fontSize=22.sp,fontWeight=FontWeight.Bold)}
 }
 item{Spacer(Modifier.height(72.dp))}
 }
 }
 if(showAdd)AddDialog({showAdd=false},{n,g,k,p,c,f,m->add(FoodEntry(name=n,grams=g,kcal=k,protein=p,carbs=c,fat=f,meal=m,date=today,time=java.time.LocalTime.now().toString().take(5)));showAdd=false})
}
@Composable private fun Macro(title:String,value:Double,color:Color,modifier:Modifier){Card(modifier,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(17.dp)){Column(Modifier.padding(12.dp)){Text(title,color=Muted,fontSize=11.sp);Text("${value.toInt()} g",color=color,fontSize=19.sp,fontWeight=FontWeight.Bold)}}}
@Composable private fun AddDialog(dismiss:()->Unit,save:(String,Double,Int,Double,Double,Double,String)->Unit){
 var name by remember{mutableStateOf("")};var grams by remember{mutableStateOf("100")};var kcal by remember{mutableStateOf("")};var p by remember{mutableStateOf("0")};var c by remember{mutableStateOf("0")};var f by remember{mutableStateOf("0")};var meal by remember{mutableStateOf("Déjeuner")};var expanded by remember{mutableStateOf(false)}
 AlertDialog(onDismissRequest=dismiss,title={Text("Ajouter un aliment")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(name,{name=it},label={Text("Aliment")},singleLine=true);OutlinedTextField(grams,{grams=it},label={Text("Quantité (g)")},singleLine=true);OutlinedTextField(kcal,{kcal=it},label={Text("Calories (kcal)")},singleLine=true);Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){OutlinedTextField(p,{p=it},label={Text("Prot. g")},modifier=Modifier.weight(1f),singleLine=true);OutlinedTextField(c,{c=it},label={Text("Gluc. g")},modifier=Modifier.weight(1f),singleLine=true);OutlinedTextField(f,{f=it},label={Text("Lip. g")},modifier=Modifier.weight(1f),singleLine=true)};Box{OutlinedButton(onClick={expanded=true}){Text(meal)};DropdownMenu(expanded,{expanded=false}){listOf("Petit-déjeuner","Déjeuner","Collation","Dîner").forEach{DropdownMenuItem(text={Text(it)},onClick={meal=it;expanded=false})}}}}},confirmButton={Button(onClick={save(name.trim(),grams.toDoubleOrNull()?:100.0,kcal.toInt(),p.toDoubleOrNull()?:0.0,c.toDoubleOrNull()?:0.0,f.toDoubleOrNull()?:0.0,meal)},enabled=name.isNotBlank()&&kcal.toIntOrNull()!=null,colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)){Text("Ajouter")}},dismissButton={TextButton(onClick=dismiss){Text("Annuler")}})
}