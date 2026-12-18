package com.lyghtkit.agentguidebook.provision

import com.lyghtkit.agentguidebook.domain.GuidelineId
import java.time.Instant

class Provision(
    val sessionId: SessionId,
    val guidelineId: GuidelineId,
    val providedAt: Instant,
)
