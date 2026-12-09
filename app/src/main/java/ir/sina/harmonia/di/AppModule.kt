package ir.sina.harmonia.di

import ir.sina.harmonia.MusicViewModel
import ir.sina.harmonia.data.LibraryStore
import ir.sina.harmonia.data.MediaStoreRepository
import ir.sina.harmonia.data.NetworkMonitor
import ir.sina.harmonia.data.SongDeleter
import ir.sina.harmonia.data.spotify.SpotifyRepository
import ir.sina.harmonia.data.spotify.SpotifyViewModel
import ir.sina.harmonia.designsystem.theme.LookViewModel
import ir.sina.harmonia.designsystem.theme.ThemeViewModel
import ir.sina.harmonia.playback.PlayerConnection
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single { MediaStoreRepository(androidContext()) }
    single { LibraryStore(androidContext()) }
    single { SongDeleter(androidContext()) }
    single { NetworkMonitor(androidContext()) }
    single { SpotifyRepository(androidContext()) }
    factory { PlayerConnection(androidContext()) }
    viewModelOf(::ThemeViewModel)
    viewModelOf(::LookViewModel)
    viewModelOf(::MusicViewModel)
    viewModelOf(::SpotifyViewModel)
}
