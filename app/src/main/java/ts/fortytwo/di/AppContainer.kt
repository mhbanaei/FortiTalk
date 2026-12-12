package ts.fortytwo.di

import android.content.Context
import ts.fortytwo.core.Clock
import ts.fortytwo.core.DispatcherProvider
import ts.fortytwo.core.Logger
import ts.fortytwo.core.SystemClock
import ts.fortytwo.core.DefaultDispatcherProvider
import ts.fortytwo.data.db.AppDatabase
import ts.fortytwo.data.repo.ChatRepository
import ts.fortytwo.data.repo.FavoritesRepository
import ts.fortytwo.data.repo.IdentitiesRepository
import ts.fortytwo.data.repo.SettingsRepository
import ts.fortytwo.data.repo.TransferRepository
import ts.fortytwo.engine.TsEngine
import ts.fortytwo.security.IdentityCrypto
import ts.fortytwo.security.KeystoreGuard
import ts.fortytwo.security.SecureStore

class AppContainer(private val context: Context) {
    val clock: Clock = SystemClock()
    val dispatchers: DispatcherProvider = DefaultDispatcherProvider()
    val logger: Logger = Logger(clock)
    val engine: TsEngine = when (val r = EngineFactory.create("ts3j-real", context)) {
        is ts.fortytwo.core.Outcome.Ok -> r.value
        is ts.fortytwo.core.Outcome.Err -> throw IllegalStateException(r.error.toString())
    }

    val database: AppDatabase = AppDatabase.get(context)
    val secureStore: SecureStore = SecureStore(context)
    val keystoreGuard: KeystoreGuard = KeystoreGuard()
    val identityCrypto: IdentityCrypto = IdentityCrypto(keystoreGuard.ensureKey())
    val settingsRepository: SettingsRepository = SettingsRepository(secureStore)
    val favoritesRepository: FavoritesRepository = FavoritesRepository(database.favoriteServerDao(), identityCrypto)
    val identitiesRepository: IdentitiesRepository = IdentitiesRepository(database.identityDao(), identityCrypto)
    val chatRepository: ChatRepository = ChatRepository(database.chatMessageDao())
    val transferRepository: TransferRepository = TransferRepository(database.transferDao())
}