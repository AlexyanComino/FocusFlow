package com.example.focusflow.di

import com.example.focusflow.core.DefaultDispatcherProvider
import com.example.focusflow.core.DispatcherProvider
import android.os.SystemClock
import com.example.focusflow.domain.ReminderScheduler
import com.example.focusflow.focus.ElapsedClock
import com.example.focusflow.reminders.AlarmReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindDispatcherProvider(impl: DefaultDispatcherProvider): DispatcherProvider

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler

    companion object {
        @Provides
        @Singleton
        fun provideClock(): Clock = Clock.systemDefaultZone()

        @Provides
        @Singleton
        fun provideElapsedClock() = ElapsedClock(SystemClock::elapsedRealtime)
    }
}
