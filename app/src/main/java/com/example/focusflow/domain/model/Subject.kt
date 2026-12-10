package com.example.focusflow.domain.model

import java.io.Serializable

/** [color] is a `#RRGGBB` string. */
data class Subject(val id: String, val name: String, val color: String) : Serializable
