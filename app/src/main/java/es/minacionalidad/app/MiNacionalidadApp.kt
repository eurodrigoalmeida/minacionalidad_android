package es.minacionalidad.app

import android.app.Application
import es.minacionalidad.app.data.Push

class MiNacionalidadApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Push.iniciar(this)
    }
}
