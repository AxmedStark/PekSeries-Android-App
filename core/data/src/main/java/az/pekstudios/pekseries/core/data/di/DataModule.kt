package az.pekstudios.pekseries.core.data.di

import az.pekstudios.pekseries.core.data.repository.AuthRepositoryImpl
import az.pekstudios.pekseries.core.data.repository.ConnectivityNetworkMonitor
import az.pekstudios.pekseries.core.data.repository.FcmTopicSynchronizer
import az.pekstudios.pekseries.core.data.repository.ShowRepositoryImpl
import az.pekstudios.pekseries.core.data.repository.SubscriptionRepositoryImpl
import az.pekstudios.pekseries.core.data.repository.TmdbIdBackfill
import az.pekstudios.pekseries.core.data.repository.UserProfileRepositoryImpl
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import az.pekstudios.pekseries.core.domain.repository.NetworkMonitor
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.domain.repository.SubscriptionBackfill
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.domain.repository.TopicSynchronizer
import az.pekstudios.pekseries.core.domain.repository.UserProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface DataModule {

    @Binds
    @Singleton
    fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    fun bindNetworkMonitor(impl: ConnectivityNetworkMonitor): NetworkMonitor

    @Binds
    @Singleton
    fun bindShowRepository(impl: ShowRepositoryImpl): ShowRepository

    @Binds
    @Singleton
    fun bindSubscriptionRepository(impl: SubscriptionRepositoryImpl): SubscriptionRepository

    @Binds
    @Singleton
    fun bindUserProfileRepository(impl: UserProfileRepositoryImpl): UserProfileRepository

    @Binds
    @Singleton
    fun bindSubscriptionBackfill(impl: TmdbIdBackfill): SubscriptionBackfill

    @Binds
    @Singleton
    fun bindTopicSynchronizer(impl: FcmTopicSynchronizer): TopicSynchronizer
}
