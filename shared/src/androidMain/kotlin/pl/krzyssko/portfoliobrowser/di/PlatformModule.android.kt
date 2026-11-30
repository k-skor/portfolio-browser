package pl.krzyssko.portfoliobrowser.di

import android.content.Context
import com.liftric.kvault.KVault
import org.koin.core.module.Module
import org.koin.dsl.module
import pl.krzyssko.portfoliobrowser.platform.VaultProvider

actual fun platformModule(): Module = module {
    single<VaultProvider> {
        val context: Context = get()
        object : VaultProvider {
            override val vault: KVault by lazy { KVault(context, "private_config") }
        }
    }
}
