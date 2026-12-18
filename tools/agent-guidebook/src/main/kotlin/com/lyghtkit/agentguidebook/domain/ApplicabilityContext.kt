package com.lyghtkit.agentguidebook.domain

data class ApplicabilityContext(
    val repository: RepositoryIdentity,
    val language: Language,
    val event: GuidelineEvent,
)
