package com.example.focusflow.domain.repository

import com.example.focusflow.domain.model.Subject

interface SubjectRepository {
    suspend fun getSubjects(): Result<List<Subject>>
    suspend fun createSubject(name: String, color: String): Result<Subject>
    suspend fun updateSubject(id: String, name: String, color: String): Result<Unit>

    /** Projects and tasks of the subject are kept and become unassigned. */
    suspend fun deleteSubject(id: String): Result<Unit>
}
