package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.http.ProjectFiles
import kotlinx.serialization.Serializable

@Serializable internal data class ProvisionInput(val sessionId: String, val files: List<String>)

internal class ProvisionEndpoint(
    private val project: ProjectFiles,
    private val provide: ProvideGuidelinesUseCase,
) {
  operator fun invoke(input: ProvisionInput) =
      provide(
          ProvisionRequest(SessionId(input.sessionId), project.root, project.resolve(input.files))
      )
}
