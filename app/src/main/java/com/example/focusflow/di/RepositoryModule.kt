package com.example.focusflow.di

import com.example.focusflow.data.project.ProjectRepositoryImpl
import com.example.focusflow.data.session.WorkSessionRepositoryImpl
import com.example.focusflow.data.subject.SubjectRepositoryImpl
import com.example.focusflow.data.task.TaskRepositoryImpl
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSubjectRepository(impl: SubjectRepositoryImpl): SubjectRepository

    @Binds
    @Singleton
    abstract fun bindProjectRepository(impl: ProjectRepositoryImpl): ProjectRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindWorkSessionRepository(impl: WorkSessionRepositoryImpl): WorkSessionRepository
}
