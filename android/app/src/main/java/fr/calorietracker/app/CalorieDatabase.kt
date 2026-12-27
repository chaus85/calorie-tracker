package fr.calorietracker.app
import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
@Entity(tableName="food_entries")
data class FoodEntry(@PrimaryKey(autoGenerate=true) val id:Long=0,val name:String,val grams:Double,val kcal:Int,val protein:Double,val carbs:Double,val fat:Double,val meal:String,val date:String)
@Entity(tableName="app_settings")
data class AppSetting(@PrimaryKey val key:String,val value:Int)
@Dao interface FoodDao {
 @Query("SELECT * FROM food_entries WHERE date=:date ORDER BY id DESC") fun observeDay(date:String):Flow<List<FoodEntry>>
 @Insert suspend fun insert(entry:FoodEntry)
 @Delete suspend fun delete(entry:FoodEntry)
 @Query("SELECT value FROM app_settings WHERE key='goal' LIMIT 1") fun observeGoalValue():Flow<Int?>
 fun observeGoal():Flow<Int> = observeGoalValue().map { it ?: 2000 }
 @Query("INSERT OR REPLACE INTO app_settings(key,value) VALUES('goal',:goal)") suspend fun setGoal(goal:Int)
}
@Database(entities=[FoodEntry::class,AppSetting::class],version=1,exportSchema=false)
abstract class CalorieDatabase:RoomDatabase(){
 abstract fun foodDao():FoodDao
 companion object {
  @Volatile private var instance:CalorieDatabase?=null
  fun get(context:Context):CalorieDatabase=instance?: synchronized(this){instance?:Room.databaseBuilder(context.applicationContext,CalorieDatabase::class.java,"calorie_tracker.db").build().also{instance=it}}
 }
}