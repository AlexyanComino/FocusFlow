package com.example.focusflow.domain.model

import java.io.Serializable
import java.time.Instant

data class Project(
    val id: String,
    val name: String,
    val subjectId: String?,
    val dueAt: Instant?,
) : Serializable
