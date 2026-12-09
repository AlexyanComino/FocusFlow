package com.example.focusflow.fakes

import com.example.focusflow.data.auth.AuthRepository
import com.example.focusflow.di.AuthModule
import com.example.focusflow.di.ProfileModule
import com.example.focusflow.di.RepositoryModule
import com.example.focusflow.domain.repository.ProfileRepository
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [AuthModule::class, ProfileModule::class, RepositoryModule::class])
abstract class TestRepositoryModule {
    @Binds @Singleton abstract fun auth(impl: FakeAuthRepository): AuthRepository
    @Binds @Singleton abstract fun profile(impl: FakeProfileRepository): ProfileRepository
    @Binds @Singleton abstract fun subjects(impl: FakeSubjectRepository): SubjectRepository
    @Binds @Singleton abstract fun projects(impl: FakeProjectRepository): ProjectRepository
    @Binds @Singleton abstract fun tasks(impl: FakeTaskRepository): TaskRepository
    @Binds @Singleton abstract fun sessions(impl: FakeWorkSessionRepository): WorkSessionRepository
}
