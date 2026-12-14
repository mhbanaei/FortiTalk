package ts.fortitalk.di

import android.content.Context
import ts.fortitalk.core.Clock
import ts.fortitalk.core.DispatcherProvider
import ts.fortitalk.core.Logger
import ts.fortitalk.core.SystemClock
import ts.fortitalk.core.DefaultDispatcherProvider
import ts.fortitalk.data.db.AppDatabase
import ts.fortitalk.data.repo.ChatRepository
import ts.fortitalk.data.repo.FavoritesRepository
import ts.fortitalk.data.repo.IdentitiesRepository
import ts.fortitalk.data.repo.SettingsRepository
import ts.fortitalk.data.repo.TransferRepository
import ts.fortitalk.engine.TsEngine
import ts.fortitalk.security.IdentityCrypto
import ts.fortitalk.security.KeystoreGuard
import ts.fortitalk.security.SecureStore

class AppContainer(private val context: Context) {
    val clock: Clock = SystemClock()
    val dispatchers: DispatcherProvider = DefaultDispatcherProvider()
    val logger: Logger = Logger(clock)
    val engine: TsEngine = when (val r = EngineFactory.create("pocketts", context)) {
        is ts.fortitalk.core.Outcome.Ok -> r.value
        is ts.fortitalk.core.Outcome.Err -> throw IllegalStateException(r.error.toString())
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