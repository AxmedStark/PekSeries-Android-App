package az.pekstudios.pekseries.feature.auth

import android.content.Context
import androidx.credentials.CredentialManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface GoogleAccountModule {

    @Binds
    fun bindGoogleAccountPicker(impl: CredentialManagerAccountPicker): GoogleAccountPicker

    companion object {
        @Provides
        fun provideCredentialManager(@ApplicationContext context: Context): CredentialManager =
            CredentialManager.create(context)
    }
}
