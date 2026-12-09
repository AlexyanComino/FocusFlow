package com.example.focusflow.domain.model

import java.time.Instant

data class Project(
    val id: String,
    val name: String,
    val subjectId: String?,
    val dueAt: Instant?,
)
