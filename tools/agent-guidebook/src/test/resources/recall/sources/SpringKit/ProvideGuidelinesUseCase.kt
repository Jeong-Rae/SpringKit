class ProvideGuidelinesUseCase
internal constructor(
    private val guidelineSearchService: SearchGuidelines,
    bind: (KFunction1<ProvisionRequest, List<MatchedGuideline>>) -> Provide,
    private val provisionRepository: Repository,
    private val clock: Clock,
    private val capture: (ProvisionRequest) -> Capture? = { null },
) {
  private val provide = bind(::recordAndProvide)

  operator fun invoke(request: ProvisionRequest): List<MatchedGuideline> = provide(request)

  @Transactional
  private fun recordAndProvide(request: ProvisionRequest): List<MatchedGuideline> {
