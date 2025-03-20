package com.product.istock.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.product.istock.database.table.*
import com.product.istock.model.*

@Database(
    version = 24,
    entities = [AttributesItem::class, NounTable::class, PoMainTable::class ,
        AllMasterItem::class,
        PVData::class,
        SiteMaster::class,
        LocationMaster::class,
        AssetTypeMaster::class,
        ClassificationHierarchyModel::class,
        PoSubTable::class, AssertImageTable::class,
        NamePlateTextTable::class, NamePlateImageTable::class,
        subpoandAssertImageCrossRef::class, subPoandNamePlateCrossRef::class,
        subPoandNamePlateTextCrossRef::class
    ]
)


@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun getDictionary(): ProjectDeo
}