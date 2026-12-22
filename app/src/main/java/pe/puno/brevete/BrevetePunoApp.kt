package pe.puno.brevete

import android.app.Application
import pe.puno.brevete.data.BreveteRepository
import pe.puno.brevete.data.db.AppDatabase

class BrevetePunoApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: BreveteRepository by lazy { BreveteRepository(this, database.breveteDao()) }
}
