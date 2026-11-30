package pl.krzyssko.portfoliobrowser.di

import com.liftric.kvault.KVault
import org.koin.core.module.Module
import org.koin.dsl.module
import pl.krzyssko.portfoliobrowser.platform.VaultProvider

actual fun platformModule(): Module = module {
    single<VaultProvider> {
        object : VaultProvider {
            override val vault: KVault by lazy { KVault("private_config") }
        }
    }
}
