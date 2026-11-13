package com.bitecoach.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.bitecoach.data.local.dao.FamilyMemberDao
import com.bitecoach.data.local.dao.GroceryListDao
import com.bitecoach.data.local.dao.ListItemDao
import com.bitecoach.data.local.dao.PriceDealDao
import com.bitecoach.data.local.dao.ProductDao
import com.bitecoach.data.local.dao.UserDao
import com.bitecoach.data.local.entity.FamilyMemberEntity
import com.bitecoach.data.local.entity.GroceryListEntity
import com.bitecoach.data.local.entity.ListItemEntity
import com.bitecoach.data.local.entity.PriceDealEntity
import com.bitecoach.data.local.entity.ProductEntity
import com.bitecoach.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        FamilyMemberEntity::class,
        ProductEntity::class,
        GroceryListEntity::class,
        ListItemEntity::class,
        PriceDealEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class BiteCoachDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun familyMemberDao(): FamilyMemberDao
    abstract fun productDao(): ProductDao
    abstract fun groceryListDao(): GroceryListDao
    abstract fun listItemDao(): ListItemDao
    abstract fun priceDealDao(): PriceDealDao
}
