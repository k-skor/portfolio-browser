package pl.krzyssko.portfoliobrowser.android.di

import androidx.lifecycle.SavedStateHandle
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import pl.krzyssko.portfoliobrowser.android.viewModel.ProfileViewModel
import pl.krzyssko.portfoliobrowser.android.viewModel.ProjectViewModel
import pl.krzyssko.portfoliobrowser.di.NAMED_AZURE
import pl.krzyssko.portfoliobrowser.di.NAMED_FIRESTORE

val androidAppModule = module {
    viewModel { (handle: SavedStateHandle) ->
        ProjectViewModel(
            handle,
            get(qualifier = NAMED_FIRESTORE),
//            get(qualifier = NAMED_AZURE),
            get())
    }
    viewModel {
        ProfileViewModel()
    }
}
