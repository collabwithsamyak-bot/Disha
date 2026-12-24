package com.disha.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.disha.app.data.local.dao.AdminDraftDao
import com.disha.app.data.local.dao.ExamDao
import com.disha.app.data.local.dao.FlashcardDao
import com.disha.app.data.local.dao.MockTestDao
import com.disha.app.data.local.dao.NoteDao
import com.disha.app.data.local.dao.PackDao
import com.disha.app.data.local.dao.QuestionDao
import com.disha.app.data.local.dao.UserPrefsDao
import com.disha.app.data.local.entity.AdminDraftEntity
import com.disha.app.data.local.entity.ChapterEntity
import com.disha.app.data.local.entity.ContentPackEntity
import com.disha.app.data.local.entity.ExamEntity
import com.disha.app.data.local.entity.FlashcardEntity
import com.disha.app.data.local.entity.InProgressTestEntity
import com.disha.app.data.local.entity.MockTestEntity
import com.disha.app.data.local.entity.QuestionEntity
import com.disha.app.data.local.entity.StudyNoteEntity
import com.disha.app.data.local.entity.SubjectEntity
import com.disha.app.data.local.entity.TestAttemptEntity
import com.disha.app.data.local.entity.UserPreferencesEntity

@Database(
    entities = [
        ExamEntity::class,
        SubjectEntity::class,
        ChapterEntity::class,
        QuestionEntity::class,
        MockTestEntity::class,
        InProgressTestEntity::class,
        TestAttemptEntity::class,
        StudyNoteEntity::class,
        FlashcardEntity::class,
        UserPreferencesEntity::class,
        ContentPackEntity::class,
        AdminDraftEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class DishaDatabase : RoomDatabase() {
    abstract fun examDao(): ExamDao
    abstract fun questionDao(): QuestionDao
    abstract fun mockTestDao(): MockTestDao
    abstract fun noteDao(): NoteDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun userPrefsDao(): UserPrefsDao
    abstract fun packDao(): PackDao
    abstract fun adminDraftDao(): AdminDraftDao

    companion object {
        @Volatile
        private var INSTANCE: DishaDatabase? = null

        fun getInstance(context: Context): DishaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DishaDatabase::class.java,
                    "disha_notebook_v1.db",
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
